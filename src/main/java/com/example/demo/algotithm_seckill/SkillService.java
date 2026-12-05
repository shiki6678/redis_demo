package com.example.demo.algotithm_seckill;

import com.example.demo.common.Seckill;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SkillService {
    private final SkillMapper skillMapper;
    public void addSeckill(Integer shopId) {
        Seckill seckill=new Seckill(shopId,100);
        skillMapper.insert(seckill);

    }
}
