package com.sams.controller;

import com.sams.common.PageResult;
import com.sams.common.Result;
import com.sams.dto.MyScoreVO;
import com.sams.dto.ScoreBatch;
import com.sams.entity.Score;
import com.sams.security.RequireRole;
import com.sams.service.ScoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 成绩管理接口。
 */
@RestController
@RequestMapping("/api/score")
@RequiredArgsConstructor
public class ScoreController {

    private final ScoreService scoreService;

    @GetMapping("/page")
    @RequireRole({1, 2})
    public Result<PageResult<Score>> page(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String stuNum,
                                          @RequestParam(required = false) String stuName,
                                          @RequestParam(required = false) String className,
                                          @RequestParam(required = false) String courseName,
                                          @RequestParam(required = false) BigDecimal minScore,
                                          @RequestParam(required = false) BigDecimal maxScore,
                                          @RequestParam(required = false) String keyword) {
        return Result.ok(scoreService.pageScores(page, size, stuNum, stuName, className,
                courseName, minScore, maxScore, keyword));
    }

    @GetMapping("/batch")
    @RequireRole({1, 2})
    public Result<List<ScoreBatch.Row>> roster(@RequestParam String courseName, @RequestParam String className) {
        return Result.ok(scoreService.roster(courseName, className));
    }

    @PostMapping("/batch")
    @RequireRole({1, 2})
    public Result<Void> saveBatchScores(@RequestBody ScoreBatch batch) {
        scoreService.saveBatchScores(batch);
        return Result.ok();
    }

    @PostMapping
    @RequireRole({1, 2})
    public Result<Void> create(@RequestBody Score score) {
        scoreService.createScore(score);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @RequireRole({1, 2})
    public Result<Void> update(@PathVariable Integer id, @RequestBody Score score) {
        scoreService.updateScore(id, score);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({2})
    public Result<Void> delete(@PathVariable Integer id) {
        scoreService.deleteScore(id);
        return Result.ok();
    }

    @GetMapping("/my")
    @RequireRole({0})
    public Result<MyScoreVO> my() {
        return Result.ok(scoreService.getMyScores());
    }
}
