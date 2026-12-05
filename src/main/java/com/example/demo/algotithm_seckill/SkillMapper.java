package com.example.demo.algotithm_seckill;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.common.Seckill;
import com.example.demo.common.Shop;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SkillMapper extends BaseMapper<Seckill> {
}
