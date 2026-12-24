package org.dromara.web.service.impl;

import cn.hutool.core.util.ObjectUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.cache.utils.LocalCacheUtils;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.domain.model.PasswordLoginBody;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.exception.user.UserException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.system.domain.vo.SysClientVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysUserService;
import org.dromara.web.domain.vo.LoginVo;
import org.dromara.web.service.IAuthStrategy;
import org.dromara.web.service.SysLoginService;
import org.springframework.stereotype.Component;

/**
 * 图形验证码登录策略（参考 sms-crm 的二次校验策略结构，验证码使用图形验证码）
 *
 * @author Jovin
 */
@Slf4j
@Component("captchaAuthStrategy")
@RequiredArgsConstructor
public class CaptchaAuthStrategy implements IAuthStrategy {

    private final SysLoginService loginService;
    private final ISysUserService userService;

    @Override
    public LoginVo login(String body, SysClientVo client) {
        PasswordLoginBody loginBody = JsonUtils.parseObject(body, PasswordLoginBody.class);
        // 校验图形验证码：前端从 /auth/code 获取 uuid+图片，提交时携带 code、uuid
        validateCaptcha(loginBody.getCode(), loginBody.getUuid());
        // 根据登录账号查询用户
        SysUserVo user = userService.selectUserByUserName(loginBody.getUsername());
        if (ObjectUtil.isNull(user)) {
            log.info("登录用户：{} 不存在.", loginBody.getUsername());
            throw new UserException("user.not.exists", loginBody.getUsername());
        }
        if (!SystemConstants.NORMAL.equals(user.getStatus())) {
            log.info("登录用户：{} 已被停用.", loginBody.getUsername());
            throw new UserException("user.blocked", loginBody.getUsername());
        }
        // 构建登录用户并登录
        LoginUser loginUser = loginService.buildLoginUser(user);
        return loginService.loginByClient(client, loginUser, null);
    }

    /**
     * 校验图形验证码
     * 校验通过后删除缓存；未获取验证码、验证码过期、验证码错误分别返回明确提示
     */
    private void validateCaptcha(String code, String uuid) {
        if (StringUtils.isBlank(uuid)) {
            throw new ServiceException("请先获取图形验证码");
        }
        if (StringUtils.isBlank(code)) {
            throw new ServiceException("请输入图形验证码");
        }
        String verifyKey = GlobalConstants.CAPTCHA_CODE_KEY + uuid;
        String captcha = LocalCacheUtils.getCacheObject(verifyKey);
        if (captcha == null) {
            throw new ServiceException("图形验证码已过期或不存在，请刷新图片后重试");
        }
        if (!StringUtils.equalsIgnoreCase(code, captcha)) {
            // 输错不删除验证码，允许用户在有效期内重新输入
            throw new ServiceException("图形验证码错误，请重新输入");
        }
        // 校验通过后删除，一次性使用
        LocalCacheUtils.deleteObject(verifyKey);
    }

}
