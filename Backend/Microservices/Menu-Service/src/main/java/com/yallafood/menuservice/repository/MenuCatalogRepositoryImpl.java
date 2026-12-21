package com.yallafood.menuservice.repository;

import com.yallafood.menuservice.entity.Menu;
import com.yallafood.menuservice.entity.StatutMenu;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class MenuCatalogRepositoryImpl implements MenuCatalogRepository {

    private final MongoTemplate mongoTemplate;

    public MenuCatalogRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<Menu> findCatalog(Integer restaurantId, StatutMenu statut, String search) {
        List<Criteria> filters = new ArrayList<>();
        if (restaurantId != null) {
            filters.add(Criteria.where("restaurantId").is(restaurantId));
        }
        if (statut != null) {
            filters.add(Criteria.where("statut").is(statut));
        }
        if (StringUtils.hasText(search)) {
            Pattern searchPattern = Pattern.compile(Pattern.quote(search.trim()), Pattern.CASE_INSENSITIVE);
            filters.add(new Criteria().orOperator(
                    Criteria.where("nom").regex(searchPattern),
                    Criteria.where("description").regex(searchPattern)));
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            Criteria criteria = new Criteria().andOperator(filters.toArray(Criteria[]::new));
            query.addCriteria(criteria);
        }

        query.with(Sort.by(Sort.Direction.ASC, "ordre", "nom", "id"));
        return mongoTemplate.find(query, Menu.class);
    }
}
