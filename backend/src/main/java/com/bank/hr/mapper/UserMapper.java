package com.bank.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bank.hr.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
