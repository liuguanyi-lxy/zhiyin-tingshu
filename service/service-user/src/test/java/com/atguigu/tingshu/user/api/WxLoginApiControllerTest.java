package com.atguigu.tingshu.user.api;

import com.atguigu.tingshu.model.user.UserInfo;
import com.atguigu.tingshu.user.service.UserInfoService;
import com.atguigu.tingshu.user.sms.SmsCodeService;
import com.atguigu.tingshu.user.util.PasswordHashUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WxLoginApiControllerTest {

    @Mock
    private UserInfoService userInfoService;
    @Mock
    private SmsCodeService smsCodeService;
    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;
    @InjectMocks
    private WxLoginApiController controller;

    @BeforeAll
    static void initTableMeta() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), UserInfo.class);
    }

    @BeforeEach
    void setUpRedis() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void registerStoresBcryptPasswordHash() {
        String rawPassword = "correct horse battery staple";
        when(userInfoService.getOne(any())).thenReturn(null);
        when(smsCodeService.isEnabled()).thenReturn(false);

        controller.register(Map.of(
                "phone", "13800138000",
                "password", rawPassword,
                "nickname", "听友"));

        ArgumentCaptor<UserInfo> userCaptor = ArgumentCaptor.forClass(UserInfo.class);
        verify(userInfoService).saveUserAndInitAccount(userCaptor.capture());
        String storedPassword = userCaptor.getValue().getPassword();
        assertTrue(storedPassword.startsWith("$2"));
        assertTrue(PasswordHashUtil.matches(rawPassword, storedPassword));
    }
}
