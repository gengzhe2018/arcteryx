package com.arcteryx.console.service;

import com.arcteryx.console.entity.IpResource;
import com.arcteryx.console.mapper.IpResourceMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IpPoolService {
    private static final String REDIS_KEY_PREFIX = "ip-resource:";

    private final IpResourceMapper mapper;
    private final StringRedisTemplate redis;

    public IpPoolService(IpResourceMapper mapper, StringRedisTemplate redis) {
        this.mapper = mapper;
        this.redis = redis;
    }

    public List<IpResource> findAll() {
        return mapper.selectList(Wrappers.emptyWrapper());
    }

    @Transactional
    public IpResource create(IpResource resource) {
        mapper.insert(resource);
        redis.opsForValue().set(REDIS_KEY_PREFIX + resource.getId(), resource.getHost());
        redis.opsForValue().set(usageKey(resource.getId()), Long.toString(resource.getUseCount()));
        return resource;
    }

    @Transactional
    public void delete(Long id) {
        mapper.deleteById(id);
        redis.delete(REDIS_KEY_PREFIX + id);
        redis.delete(usageKey(id));
    }

    @Transactional
    public IpResource recordUse(Long id) {
        IpResource resource;
        String metadataKey = REDIS_KEY_PREFIX + id;
        String counterKey = usageKey(id);
        if (!Boolean.TRUE.equals(redis.hasKey(metadataKey))
            || !Boolean.TRUE.equals(redis.hasKey(counterKey))) {
            resource = mapper.selectById(id);
            if (resource == null) {
                throw new IllegalArgumentException("IP resource not found: " + id);
            }
            redis.opsForValue().setIfAbsent(metadataKey, resource.getHost());
            redis.opsForValue().setIfAbsent(counterKey, Long.toString(resource.getUseCount()));
        } else {
            resource = new IpResource();
            resource.setId(id);
        }

        Long count = redis.opsForValue().increment(counterKey);
        if (count == null) {
            throw new IllegalStateException("Unable to increment IP resource usage counter: " + id);
        }
        resource.setUseCount(count);
        return resource;
    }

    public void syncUseCounts() {
        for (IpResource resource : mapper.selectList(Wrappers.emptyWrapper())) {
            String value = redis.opsForValue().get(usageKey(resource.getId()));
            if (value != null) {
                resource.setUseCount(Long.parseLong(value));
                mapper.updateById(resource);
            }
        }
    }

    private static String usageKey(Long id) {
        return REDIS_KEY_PREFIX + id + ":uses";
    }
}
