package com.myfocusnews.repository;

import com.myfocusnews.model.Comment;
import com.myfocusnews.model.News;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByNewsOrderByCreatedAtDesc(News news);
}
