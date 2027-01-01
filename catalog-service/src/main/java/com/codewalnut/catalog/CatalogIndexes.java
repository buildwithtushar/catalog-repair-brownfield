package com.codewalnut.catalog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@Component
public class CatalogIndexes implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CatalogIndexes.class);
    private final MongoTemplate mongo;

    public CatalogIndexes(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void run(ApplicationArguments args) {
        var indexes = mongo.indexOps(Product.class);
        indexes.ensureIndex(new Index().on("active", Direction.ASC)
                .on("nameKey", Direction.ASC).on("_id", Direction.ASC).named("active_name_id"));
        indexes.ensureIndex(new Index().on("active", Direction.ASC)
                .on("category", Direction.ASC).on("nameKey", Direction.ASC)
                .on("_id", Direction.ASC).named("active_category_name_id"));
        log.info("Catalog search indexes ready");
    }
}
