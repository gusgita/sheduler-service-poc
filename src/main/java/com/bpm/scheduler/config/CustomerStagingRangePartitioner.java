package com.bpm.scheduler.config;

import com.bpm.scheduler.repository.CustomerStagingRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.stereotype.Component;

@Component
public class CustomerStagingRangePartitioner implements Partitioner {

    private final CustomerStagingRepository customerStagingRepository;

    public CustomerStagingRangePartitioner(CustomerStagingRepository customerStagingRepository) {
        this.customerStagingRepository = customerStagingRepository;
    }

    @Override
    public Map<String, ExecutionContext> partition(int gridSize) {
        Map<String, ExecutionContext> partitions = new LinkedHashMap<>();
        List<Object[]> result = customerStagingRepository.findPendingMinMaxId();
        Object[] minMax = (result == null || result.isEmpty()) ? null : result.get(0);

        if (minMax == null || minMax.length != 2 || minMax[0] == null || minMax[1] == null) {
            ExecutionContext emptyPartition = new ExecutionContext();
            emptyPartition.putLong("minId", 0L);
            emptyPartition.putLong("maxId", -1L);
            partitions.put("partition-0", emptyPartition);
            return partitions;
        }

        long minId = ((Number) minMax[0]).longValue();
        long maxId = ((Number) minMax[1]).longValue();
        int safeGridSize = Math.max(gridSize, 1);
        long targetSize = Math.max(1, (maxId - minId + 1) / safeGridSize);

        int partitionNumber = 0;
        long start = minId;
        while (start <= maxId) {
            long end = Math.min(start + targetSize, maxId);
            ExecutionContext context = new ExecutionContext();
            context.putLong("minId", start);
            context.putLong("maxId", end);
            partitions.put("partition-" + partitionNumber++, context);
            start = end + 1;
        }

        return partitions;
    }
}
