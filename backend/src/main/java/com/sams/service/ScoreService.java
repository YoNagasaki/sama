package com.sams.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.sams.common.PageResult;
import com.sams.dto.MyScoreVO;
import com.sams.dto.ScoreBatch;
import com.sams.entity.Score;

import java.math.BigDecimal;
import java.util.List;

public interface ScoreService extends IService<Score> {

    PageResult<Score> pageScores(long page, long size, String stuNum, String stuName, String className,
                                 String courseName, BigDecimal minScore, BigDecimal maxScore, String keyword);

    List<ScoreBatch.Row> roster(String courseName, String className);

    void saveBatchScores(ScoreBatch batch);

    void createScore(Score score);

    void updateScore(Integer id, Score score);

    void deleteScore(Integer id);

    MyScoreVO getMyScores();
}
