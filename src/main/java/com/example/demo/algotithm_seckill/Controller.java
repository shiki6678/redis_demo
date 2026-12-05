package com.example.demo.algotithm_seckill;

import com.example.demo.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/redis")
public class Controller {
    private final SkillService skillService;
    @PostMapping("/add")
    public Result addSeckill(@RequestBody Integer shopId){
        skillService.addSeckill(shopId);
        return Result.success();
    }
}
