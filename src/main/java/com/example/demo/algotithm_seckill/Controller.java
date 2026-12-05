package com.example.demo.algotithm_seckill;

import com.example.demo.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/redis")
public class Controller {
    private final SkillService skillService;
    private final OrderWriteService orderWriteService;
    @PostMapping("/add")
    public Result addSeckill(@RequestParam Integer shopId){
        skillService.addSeckill(shopId);
        return Result.success();
    }

    @PostMapping("/get")
    public Result getSeckill(@RequestParam Integer shopId,
                             @RequestParam Integer userId){

        return skillService.getSeckill(shopId,userId);
    }

    @GetMapping("/order")
    public Result getOrder(@RequestParam Integer shopId,
                           @RequestParam Integer userId) {
        return orderWriteService.getOrder(shopId, userId);
    }
}
