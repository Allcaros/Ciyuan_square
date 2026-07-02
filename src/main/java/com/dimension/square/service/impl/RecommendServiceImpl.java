package com.dimension.square.service.impl;

import com.dimension.square.service.RecommendService;
import com.dimension.square.util.MockJsonUtil;
import com.dimension.square.vo.HomeRecommendVO;
import org.springframework.stereotype.Service;

@Service
public class RecommendServiceImpl implements RecommendService {

    @Override
    public HomeRecommendVO home(Long userId) {
        return MockJsonUtil.readData("home.json", HomeRecommendVO.class);
    }
}
