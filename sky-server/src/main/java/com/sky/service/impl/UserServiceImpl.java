package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.sky.constant.JwtClaimsConstant;
import com.sky.constant.MessageConstant;
import com.sky.dto.UserLoginDTO;
import com.sky.entity.User;
import com.sky.exception.LoginFailedException;
import com.sky.mapper.UserMapper;
import com.sky.properties.JwtProperties;
import com.sky.properties.WeChatProperties;
import com.sky.service.UserService;
import com.sky.utils.HttpClientUtil;
import com.sky.utils.JwtUtil;
import com.sky.vo.UserLoginVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    private final String URL = "https://api.weixin.qq.com/sns/jscode2session";

    @Autowired
    private WeChatProperties weChatProperties;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private JwtProperties jwtProperties;

    /**
     * 微信小程序的登录
     * @param userLoginDTO
     * @return
     */
    @Override
    public UserLoginVO login(UserLoginDTO userLoginDTO) {
        //1.调用微信接口，获取当前用户的openid
        String openid = getOpenid(userLoginDTO.getCode());

        //2.判断openid是否为空，空则抛出业务异常
        if (openid == null){
            throw new LoginFailedException(MessageConstant.LOGIN_FAILED);
        }

        //3.判断当前用户是否为新用户
        User user = userMapper.QueryByOpenId(openid);

        //4.如果是新用户则写入到数据库中
        if (user == null){
            user = User.builder().createTime(LocalDateTime.now()).openid(openid).build();
            userMapper.insert(user);
        }

        //5.封装返回数据
        Map<String, Object> claims = new HashMap<>();
        claims.put(JwtClaimsConstant.USER_ID,user.getId());
        String token = JwtUtil.createJWT(jwtProperties.getUserSecretKey(),jwtProperties.getUserTtl(),claims);

        UserLoginVO aa = UserLoginVO.builder().openid(openid).token(token).id(user.getId()).build();
        return aa;
    }


    /**
     * 使用前端传过来的code发送get请求获取openid
     * @param code
     * @return
     */
    private String getOpenid(String code){
        Map<String, String> mp = new HashMap<>();
        mp.put("appid", weChatProperties.getAppid());
        mp.put("secret",weChatProperties.getSecret());
        mp.put("js_code",code);
        mp.put("grant_type","authorization_code");
        String s = HttpClientUtil.doGet(URL, mp);
        JSONObject jsonObject = JSON.parseObject(s);
        String openid = jsonObject.getString("openid");
        return openid;
    }
}


