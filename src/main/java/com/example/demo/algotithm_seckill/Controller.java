package com.example.demo.algotithm_seckill;

import com.example.demo.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/redis")
public class Controller {
    private final SkillService skillService;
    @PostMapping("/add")
    public Result addSeckill(@RequestParam Integer shopId){
        skillService.addSeckill(shopId);
        return Result.success();
    }

    @PostMapping("/get")
    public Result getSeckill(@RequestParam Integer shopId,
                             @RequestParam Integer userId){

        return Result.success(skillService.getSeckill(shopId,userId));
    }

}
