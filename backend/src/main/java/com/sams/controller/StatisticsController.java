package com.sams.controller;

import com.sams.common.Result;
import com.sams.dto.StatisticsVO;
import com.sams.security.RequireRole;
import com.sams.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统计报表接口。
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
@RequireRole({1, 2})
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping
    public Result<StatisticsVO> statistics(@RequestParam(required = false) String className,
                                           @RequestParam(required = false) String courseName) {
        return Result.ok(statisticsService.getStatistics(className, courseName));
    }
}
