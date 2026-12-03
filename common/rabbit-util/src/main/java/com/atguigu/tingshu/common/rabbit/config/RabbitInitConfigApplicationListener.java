package com.atguigu.tingshu.common.rabbit.config;

import com.alibaba.fastjson.JSON;
import com.atguigu.tingshu.common.rabbit.entity.GuiguCorrelationData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * RabbitMQ 消息发送回调及失败重试配置监听器。
 *
 * <p>Spring 将此类作为组件注册，并在应用发布 {@link ApplicationReadyEvent} 后调用监听方法。
 * 监听器随后给 {@link RabbitTemplate} 注册 publisher confirm 和 return 回调：</p>
 * <ul>
 *     <li>confirm 用于获知 Broker 是否接收了消息并到达 Exchange；</li>
 *     <li>return 用于处理消息到达 Exchange、但未能路由到队列的情况。</li>
 * </ul>
 *
 * <p>重试所需的消息内容、目标 Exchange、Routing Key 和重试次数从 Redis 中恢复，
 * 这样回调触发时仍能重新构造并发送原消息。</p>
 */
@Slf4j
@Component
public class RabbitInitConfigApplicationListener implements ApplicationListener<ApplicationReadyEvent> {

    /**
     * 同一条消息允许再次发送的最大次数，不包含最初的首次发送。
     * 当 Redis 中记录的重试次数已达到此值时，不再发送并记录错误日志。
     */
    private static final int MAX_RETRY = 3;

    /**
     * 重试元数据在 Redis 中保留的时长（分钟）。
     * 应与负责保存消息元数据的 RabbitService 使用相同的过期时间。
     */
    private static final long METADATA_TTL_MINUTES = 10;

    /**
     * Spring AMQP 的消息发送模板。
     * 本类在应用就绪后为它注册回调，并通过它重新发送失败消息。
     */
    @Autowired
    private RabbitTemplate rabbitTemplate;

    /**
     * 用于读取和更新消息重试元数据的 Redis 操作模板。
     * Redis 中以 correlation id 为 key，value 保存序列化后的 GuiguCorrelationData。
     */
    @Autowired
    private RedisTemplate redisTemplate;

    /**
     * Spring 发布应用就绪事件时执行。
     *
     * <p>{@link ApplicationReadyEvent} 表示 Spring Boot 完成启动流程、应用已准备好提供服务。
     * 此时注册 RabbitTemplate 的全局发送结果回调，后续通过该模板发送的消息会使用这些回调。</p>
     *
     * @param event 应用就绪事件；本方法只用它作为触发时机，不读取事件中的其他信息
     */
    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        // 将 confirm/return 的处理逻辑集中配置到 RabbitTemplate 上。
        this.setupCallbacks();
    }

    /**
     * 注册 RabbitTemplate 的两类发送结果回调。
     *
     * <p>confirm 回答“Broker 是否接收了消息并将其交给 Exchange”，不等于消费者已处理消息；
     * return 回答“消息虽然到达 Exchange，但是否成功路由到某个队列”。因此，消息到达
     * Exchange 但无匹配队列时，可能会进入 return 处理，同时 Broker 仍确认接收了消息。</p>
     *
     * <p>这些回调是异步的，执行时通过消息的 correlation id 从 Redis 找回重发所需的数据。</p>
     */
    private void setupCallbacks() {

        // confirm 回调：ack=true 表示 Broker 确认接收；ack=false 时按 correlation id 尝试重发。
        this.rabbitTemplate.setConfirmCallback((correlationData, ack, reason) -> {
            if (ack) {
                // 这里只表示 Exchange 层确认成功，不表示消息已进入队列或已被消费者处理。
                log.info("消息发送到Exchange成功：{}", correlationData);
            } else {
                // reason 是 Broker 返回的失败原因；根据 CorrelationData 中的 id 读取重试元数据。
                log.error("消息发送到Exchange失败：{}", reason);

                // 复用统一的重试入口，重试次数从 Redis 读取，避免仅在内存对象上计数。
                this.retrySendMsg(correlationData);
            }
        });

        // return 回调：消息无法从 Exchange 路由到队列时调用；成功路由时不会触发。
        this.rabbitTemplate.setReturnsCallback(returned -> {
            // 记录被退回的消息及 Broker 提供的原因、Exchange 和 Routing Key，便于排查路由配置。
            log.error("Returned: " + returned.getMessage() + "\nreplyCode: " + returned.getReplyCode()
                    + "\nreplyText: " + returned.getReplyText() + "\nexchange/rk: "
                    + returned.getExchange() + "/" + returned.getRoutingKey());

            // return 回调提供的是 ReturnedMessage；从消息属性中取出发送时关联的 id，
            // 后续用它作为 Redis key 找回完整重发元数据。
            String redisKey = returned.getMessage().getMessageProperties().getHeader("spring_returned_message_correlation");
            // 缺少 id 时无法定位 Redis 元数据，因此不能安全地重建原消息；记录后交由对账兜底。
            if (!StringUtils.hasText(redisKey)) {
                log.error("[消息重试] 返回消息缺少 correlation id，无法重试，exchange/rk: {}/{}",
                        returned.getExchange(), returned.getRoutingKey());
                return;
            }
            // 与 confirm 路径使用同一重试逻辑及同一 Redis 计数。
            this.retrySendMsg(redisKey);
        });
    }

    /**
     * confirm 回调使用的重试入口：将 Spring AMQP 的关联对象转换为其 id。
     *
     * <p>{@code CorrelationData} 是发送消息时附带的关联信息，并非消息业务体本身。
     * 如果回调没有提供关联对象或 id，则下层方法会直接放弃重试。</p>
     *
     * @param correlationData confirm 回调返回的消息关联信息
     */
    private void retrySendMsg(CorrelationData correlationData) {
        // 统一转换为 id 后交给 String 重载，确保两种回调都执行完全相同的重试流程。
        retrySendMsg(correlationData == null ? null : correlationData.getId());
    }

    /**
     * 根据关联 id 从 Redis 恢复消息并执行一次受次数限制的重发。
     *
     * <p>重试计数以 Redis 中最新的元数据为准：读取后先将次数加一并续期写回，再执行发送。
     * 因此 confirm 与 return 两种回调共享同一份计数，且后续重试再次失败时已递增的次数不会丢失。</p>
     *
     * <p>若关联 id 为空、Redis 元数据不存在或重试次数达到上限，则记录/跳过重发。
     * Redis 内容需要能反序列化为 {@link GuiguCorrelationData}；格式错误等 JSON 解析异常
     * 没有在本方法中捕获。</p>
     *
     * @param correlationId 发送消息时使用的关联 id，同时也是 Redis 元数据的 key
     */
    private void retrySendMsg(String correlationId) {
        // 没有可用于查 Redis 的有效 id，就无法恢复原消息。
        if (!StringUtils.hasText(correlationId)) {
            return;
        }
        // 读取发送消息时保存的重试元数据，其中包含消息体、路由信息和当前重试次数。
        String correlationDataStr = (String) redisTemplate.opsForValue().get(correlationId);
        if (!StringUtils.hasText(correlationDataStr)) {
            // 元数据可能已过期或丢失；不凭空构造消息，留给对账任务处理。
            log.error("[消息重试] 重试元数据已丢失（Redis 过期/丢失），放弃重试，id={}，请通过对账任务兜底", correlationId);
            return;
        }
        // 将 Redis 中保存的 JSON 还原为包含原始消息和发送参数的对象。
        GuiguCorrelationData gmallCorrelationData = JSON.parseObject(correlationDataStr, GuiguCorrelationData.class);
        if (gmallCorrelationData.getRetryCount() >= MAX_RETRY) {
            // retryCount 记录的是已经进行过的重发次数；达到上限后不再进行下一次重发。
            log.error("[消息重试] 生产者超过最大重试次数，id={}，请人工处理", correlationId);
            return;
        }
        // 先递增并持久化重试次数，再发消息；同时刷新 Redis 元数据 TTL。
        gmallCorrelationData.setRetryCount(gmallCorrelationData.getRetryCount() + 1);
        redisTemplate.opsForValue().set(gmallCorrelationData.getId(),
                JSON.toJSONString(gmallCorrelationData), METADATA_TTL_MINUTES, java.util.concurrent.TimeUnit.MINUTES);
        log.info("[消息重试] 第 {} 次重发，id={}", gmallCorrelationData.getRetryCount(), gmallCorrelationData.getId());
        // 根据原消息类型重发。延迟消息必须重新设置延迟属性，否则重发后会变成立即投递。
        if (gmallCorrelationData.isDelay()) {
            // delayTime 以秒保存，这里换算为 RabbitMQ 延迟插件使用的毫秒数。
            rabbitTemplate.convertAndSend(gmallCorrelationData.getExchange(), gmallCorrelationData.getRoutingKey(), gmallCorrelationData.getMessage(), message -> {
                message.getMessageProperties().setDelay(gmallCorrelationData.getDelayTime() * 1000);
                return message;
            }, gmallCorrelationData);
        } else {
            // 普通消息复用原 Exchange、Routing Key、消息体和 CorrelationData。
            rabbitTemplate.convertAndSend(gmallCorrelationData.getExchange(), gmallCorrelationData.getRoutingKey(), gmallCorrelationData.getMessage(), gmallCorrelationData);
        }
    }

}
