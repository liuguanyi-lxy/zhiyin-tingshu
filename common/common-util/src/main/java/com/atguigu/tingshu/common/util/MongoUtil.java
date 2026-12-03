package com.atguigu.tingshu.common.util;

import lombok.Getter;

/**
 * MongoDB 集合路由工具。
 *
 * <p>根据集合枚举中的逻辑集合前缀和分区数，以及调用方提供的路由值，生成实际集合名。
 * 例如，用户听取进度集合使用 100 个分区，路由值为 1009 时生成
 * {@code userListenProcess_9}。</p>
 *
 * <p>本类只负责计算集合名称，不创建集合，也不执行 MongoDB 读写操作。实际使用时，
 * 数据库中必须已存在对应名称的集合，或由应用的其他机制负责创建。</p>
 */
public class MongoUtil {

    /**
     * 需要按路由值分布存储的逻辑集合定义。
     *
     * <p>每个枚举项都由集合名前缀和分区数构成；{@link #getCollectionName} 使用路由值对分区数取余，
     * 并把余数作为集合名后缀。</p>
     */
    @Getter
    public enum MongoCollectionEnum {

        /** 用户订阅记录，按 100 个逻辑分区路由。 */
        USER_SUBSCRIBE(100,"userSubscribe"),
        /** 用户收藏记录，按 100 个逻辑分区路由。 */
        USER_COLLECT(100,"userCollect"),
        /** 用户收听进度，按 100 个逻辑分区路由。 */
        USER_LISTEN_PROCESS(100,"userListenProcess"),
        /** 评论记录，按 100 个逻辑分区路由。 */
        COMMENT(100,"comment"),
        /** 评论点赞记录，按 100 个逻辑分区路由。 */
        COMMENT_PRAISE(100,"commentPraise"),
        ;

        /** 逻辑分区数量；必须为正数，供路由取余使用。 */
        private Integer partition;

        /** 实际 MongoDB 集合名的固定前缀。 */
        private String collectionPrefix;

        /**
         * 定义一个逻辑集合及其路由配置。
         *
         * @param partition 逻辑分区数量，正常配置应为正数
         * @param collectionPrefix 实际 MongoDB 集合名的固定前缀
         */
        MongoCollectionEnum(Integer partition, String collectionPrefix) {
            this.partition = partition;
            this.collectionPrefix = collectionPrefix;
        }

    }

    /**
     * 根据路由值计算实际 MongoDB 集合名。
     *
     * <p>集合名格式为 {@code 前缀_余数}，其中余数为 {@code route % partition}。
     * 例如，前缀为 {@code userListenProcess}、分区数为 100、路由值为 1009 时，
     * 集合名为 {@code userListenProcess_9}；路由值 100 则得到
     * {@code userListenProcess_0}。相同前缀、分区数和余数的路由值会映射到同一集合。</p>
     *
     * <p>此方法不校验参数：调用方应传入非 null 的路由值和集合枚举，且分区数应大于 0。
     * 路由值为 null、枚举为 null 或分区数为 0 时会发生运行时异常；负路由值会沿用 Java
     * 取余规则得到负余数，因此路由值通常应为非负业务标识。</p>
     *
     * @param mongoCollection 目标逻辑集合的配置，提供集合名前缀和分区数
     * @param route 用于确定分区的路由值，常见场景为用户 ID
     * @return 按 {@code 前缀_余数} 规则组成的集合名
     */
    public static String getCollectionName(MongoCollectionEnum mongoCollection, Long route) {
        return mongoCollection.getCollectionPrefix() + "_" + route % mongoCollection.getPartition();
    }
}
