package com.myfocusnews.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        // 0. Drop triggers first to avoid dependency issues or stale triggers
        jdbcTemplate.execute("DROP TRIGGER IF EXISTS news_ai");
        jdbcTemplate.execute("DROP TRIGGER IF EXISTS news_ad");
        jdbcTemplate.execute("DROP TRIGGER IF EXISTS news_au");

        // 1. Standard tables (news, users, comments) are now handled by Hibernate (ddl-auto=update)
        // We do NOT need to create them manually here.

        // 2. Create FTS5 virtual table
        // We do NOT use 'fts.' prefix because we are using a single database.
        // Drop it first to ensure clean state and correct tokenizer
        jdbcTemplate.execute("DROP TABLE IF EXISTS news_fts");
        
        jdbcTemplate.execute("CREATE VIRTUAL TABLE IF NOT EXISTS news_fts USING fts5(" +
                "title, content, tokenize='trigram'" +
                ");");

        // 3. Create Triggers to keep FTS index in sync with main table
        // INSERT Trigger
        jdbcTemplate.execute("CREATE TRIGGER IF NOT EXISTS news_ai AFTER INSERT ON news BEGIN " +
                "  INSERT INTO news_fts(rowid, title, content) VALUES (new.rowid, new.title, new.content); " +
                "END;");

        // DELETE Trigger
        jdbcTemplate.execute("CREATE TRIGGER IF NOT EXISTS news_ad AFTER DELETE ON news BEGIN " +
                "  INSERT INTO news_fts(news_fts, rowid, title, content) VALUES('delete', old.rowid, old.title, old.content); " +
                "END;");

        // UPDATE Trigger
        jdbcTemplate.execute("CREATE TRIGGER IF NOT EXISTS news_au AFTER UPDATE ON news BEGIN " +
                "  INSERT INTO news_fts(news_fts, rowid, title, content) VALUES('delete', old.rowid, old.title, old.content); " +
                "  INSERT INTO news_fts(rowid, title, content) VALUES (new.rowid, new.title, new.content); " +
                "END;");
        
        // 4. Populate FTS from existing news
        try {
            Integer newsCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM news", Integer.class);
            jdbcTemplate.execute("INSERT INTO news_fts(rowid, title, content) SELECT rowid, title, content FROM news;");
        } catch (Exception e) {
            // Ignore if population fails (e.g. duplicate rowid if not completely empty, though we dropped table)
        }
    }
}
