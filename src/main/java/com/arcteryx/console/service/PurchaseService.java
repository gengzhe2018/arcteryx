package com.arcteryx.console.service;

import com.arcteryx.console.entity.PurchaseResult;
import com.arcteryx.console.mapper.PurchaseResultMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PurchaseService {
    private final PurchaseResultMapper mapper;

    public PurchaseService(PurchaseResultMapper mapper) {
        this.mapper = mapper;
    }

    public List<PurchaseResult> findAll() {
        return mapper.selectList(Wrappers.emptyWrapper());
    }

    public PurchaseResult create(PurchaseResult result) {
        mapper.insert(result);
        return result;
    }
}
