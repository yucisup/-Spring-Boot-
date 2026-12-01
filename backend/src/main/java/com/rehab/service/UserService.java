package com.rehab.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rehab.common.BusinessException;
import com.rehab.common.PageResult;
import com.rehab.entity.User;
import com.rehab.mapper.UserMapper;
import com.rehab.vo.UserVO;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public PageResult<UserVO> page(String role, String keyword, long page, long size) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.eq(StringUtils.hasText(role), User::getRole, role);
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(User::getUsername, keyword).or().like(User::getRealName, keyword)
                    .or().like(User::getPhone, keyword));
        }
        qw.orderByDesc(User::getId);
        Page<User> p = userMapper.selectPage(new Page<>(page, size), qw);
        List<UserVO> records = p.getRecords().stream().map(authService::toVO).toList();
        return PageResult.of(p.getTotal(), records);
    }

    public UserVO get(Long id) {
        return authService.toVO(require(id));
    }

    public UserVO create(User user) {
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            user.setPassword("123456");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        userMapper.insert(user);
        return authService.toVO(user);
    }

    public UserVO update(Long id, User user) {
        User db = require(id);
        if (StringUtils.hasText(user.getPassword())) {
            db.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        if (user.getRealName() != null) {
            db.setRealName(user.getRealName());
        }
        if (user.getPhone() != null) {
            db.setPhone(user.getPhone());
        }
        if (user.getRole() != null) {
            db.setRole(user.getRole());
        }
        if (user.getGender() != null) {
            db.setGender(user.getGender());
        }
        if (user.getStatus() != null) {
            db.setStatus(user.getStatus());
        }
        userMapper.updateById(db);
        return authService.toVO(db);
    }

    public void delete(Long id) {
        userMapper.deleteById(id);
    }

    public User require(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }
}
