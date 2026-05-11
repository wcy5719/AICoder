package com.wc.aicoder.service.impl;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.dto.user.UserQueryRequest;
import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.mapper.UserMapper;
import com.wc.aicoder.model.enums.UserRoleEnum;
import com.wc.aicoder.model.vo.LoginUserVO;
import com.wc.aicoder.model.vo.UserVO;
import com.wc.aicoder.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static com.wc.aicoder.constant.UserConstant.USER_LOGIN_STATE;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    //1.用户登陆的参数验证
    public long userRegister(String userAccount,String userPassword,String checkPassword){

        if(StrUtil.hasBlank(userAccount,userPassword,checkPassword)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"参数为空");
        }

        if(userAccount.length()<4){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"账号长度过短");
        }

        if(userPassword.length()<8 || checkPassword.length()<8){

            throw new BusinessException(ErrorCode.PARAMS_ERROR,"密码长度过短");
        }
        if(!userPassword.equals(checkPassword)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"两次输入的密码不一致");
        }

        //2.查询用户是否已经存在
        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("userAccount",userAccount);
        long count = this.mapper.selectCountByQuery(queryWrapper);
        if(count > 0){//这里判断的逻辑是查找的记录如果有相同的count就会 + 1

            throw new BusinessException(ErrorCode.PARAMS_ERROR,"账号重复");
        }

        //3.加密密码
        String encryptPassword = getEncryptPassword(userPassword);

        //4.创建用户，插入数据库
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserName("nobody");
        user.setUserRole(UserRoleEnum.USER.getValue());
        boolean saveResult = this.save(user);
        if(!saveResult){
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"注册失败，数据库错误");
        }

        return user.getId();
    }
    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtil.copyProperties(user, loginUserVO);
        return loginUserVO;
    }//这是干嘛的？

    @Override
    public LoginUserVO userLogin(String userAccount,String userPassword,HttpServletRequest request){

        if(StrUtil.hasBlank(userAccount,userPassword)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"参数为空");
        }

        if(userAccount.length()<4){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"账号长度太短");
        }

        if(userPassword.length()<8){

            throw new BusinessException(ErrorCode.PARAMS_ERROR,"密码长度太短");
        }

        String encryptPassword = getEncryptPassword(userPassword);

        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("userAccount",userAccount);
        queryWrapper.eq("userPassword",encryptPassword);
        User user = this.mapper.selectOneByQuery(queryWrapper);
        if(user == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"用户不存在或者密码错误");
        }

        request.getSession().setAttribute(USER_LOGIN_STATE,user);

        return this.getLoginUserVO(user);
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UserServiceImpl.class);

    @Override
    public User getLoginUser(HttpServletRequest request){
        // 记录Session ID和请求信息，用于调试
        String sessionId = request.getSession().getId();
        log.info("Session ID: {}", sessionId);
        log.info("Request URL: {}", request.getRequestURL());
        log.info("Request Method: {}", request.getMethod());
        
        Object userObject = request.getSession().getAttribute(USER_LOGIN_STATE);
        log.info("User object in session: {}", userObject);
        
        User currentUser = (User)userObject;
        if(currentUser == null){
            log.info("User object is null, throwing NOT_LOGIN_ERROR");
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        long userId = currentUser.getId();
        log.info("User ID from session: {}", userId);
        
        currentUser = this.getById(userId);
        log.info("User object from database: {}", currentUser);
        
        if(currentUser == null){
            log.info("User not found in database, throwing NOT_LOGIN_ERROR");
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        return currentUser;
    }
    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtil.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVOList(List<User> userList){

        if(CollUtil.isEmpty(userList)){
            return new ArrayList<>();
        }

        return userList.stream()
                .map(this :: getUserVO)
                .collect(Collectors.toList());
    }


    @Override
    //用户登出
    public boolean userLogout(HttpServletRequest request){//判断用户是否已经登陆
        //首先判断用户是否登陆
        Object userObject = request.getSession().getAttribute(USER_LOGIN_STATE);
        if(userObject == null){
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"用户未登陆");
        }
        //然后直接登出：移除登陆状态
        //原来登陆的状态是通过上下文属性进行确认的
        request.getSession().removeAttribute(USER_LOGIN_STATE);
        return true;
    }

    @Override
    public QueryWrapper getQueryWrapper(UserQueryRequest userQueryRequest){
        if(userQueryRequest == null){

            throw new BusinessException(ErrorCode.PARAMS_ERROR,"请求参数为空");
        }
        //从请求消息中提取到用户的信息
        Long id = userQueryRequest.getId();
        String userAccount = userQueryRequest.getUserAccount();
        String userName = userQueryRequest.getUsername();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortFile = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        return QueryWrapper.create()//然后执行插入语句
                .eq("id",id)
                .eq("userRole",userRole)
                .like("username",userName)
                .like("userProfile",userProfile)
                .orderBy(sortFile,"ascend".equals(sortOrder));
    }

    @Override
    public String getEncryptPassword(String password){
        final String SALT = "wccc";//给密码加上了盐值，这样再加密就很保险了，不会被轻易破解出来，虽然这里还是用的一种比较简单的MD5加密
        return DigestUtils.md5Hex((password + SALT).getBytes(StandardCharsets.UTF_8));
    }







}
