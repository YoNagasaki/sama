package com.sams.dto;

import com.sams.entity.Score;
import lombok.Data;

import java.util.List;

@Data
public class MyScoreVO {

    private List<Score> list;

    private ScoreSummary summary;
}
