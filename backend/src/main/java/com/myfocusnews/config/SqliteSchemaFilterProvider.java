package com.myfocusnews.config;

import org.hibernate.boot.model.relational.Namespace;
import org.hibernate.boot.model.relational.Sequence;
import org.hibernate.mapping.Table;
import org.hibernate.tool.schema.spi.SchemaFilter;
import org.hibernate.tool.schema.spi.SchemaFilterProvider;

public class SqliteSchemaFilterProvider implements SchemaFilterProvider {

    @Override
    public SchemaFilter getCreateFilter() {
        return new SqliteSchemaFilter();
    }

    @Override
    public SchemaFilter getDropFilter() {
        return new SqliteSchemaFilter();
    }

    @Override
    public SchemaFilter getMigrateFilter() {
        return new SqliteSchemaFilter();
    }

    @Override
    public SchemaFilter getValidateFilter() {
        return new SqliteSchemaFilter();
    }

    @Override
    public SchemaFilter getTruncatorFilter() {
        return new SqliteSchemaFilter();
    }
}

class SqliteSchemaFilter implements SchemaFilter {

    @Override
    public boolean includeNamespace(Namespace namespace) {
        return true;
    }

    @Override
    public boolean includeTable(Table table) {
        if (table.getName() == null) return true;
        String name = table.getName().toLowerCase();
        // Ignore FTS virtual tables
        if (name.endsWith("_fts") || name.startsWith("news_fts")) {
            return false;
        }
        return true;
    }

    @Override
    public boolean includeSequence(Sequence sequence) {
        return true;
    }
}
