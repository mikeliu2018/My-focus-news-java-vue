package com.myfocusnews.controller;

import com.myfocusnews.model.Comment;
import com.myfocusnews.model.News;
import com.myfocusnews.model.User;
import com.myfocusnews.repository.CommentRepository;
import com.myfocusnews.repository.NewsRepository;
import com.myfocusnews.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/comments")
public class CommentController {

    @Autowired
    CommentRepository commentRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    NewsRepository newsRepository;

    @GetMapping("/{newsId}")
    public List<Map<String, Object>> getComments(@PathVariable String newsId) {
        News news = newsRepository.findById(newsId)
                .orElseThrow(() -> new RuntimeException("News not found with id: " + newsId));

        return commentRepository.findByNewsOrderByCreatedAtDesc(news).stream().map(comment -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", comment.getId());
            map.put("content", comment.getContent());
            map.put("createdAt", comment.getCreatedAt());
            map.put("username", comment.getUser().getName()); 
            return map;
        }).collect(Collectors.toList());
    }

    @PostMapping("/{newsId}")
    public ResponseEntity<?> addComment(@PathVariable String newsId,
                                      @RequestBody Map<String, String> payload,
                                      @AuthenticationPrincipal UserDetails userDetails) {

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with email: " + userDetails.getUsername()));

        News news = newsRepository.findById(newsId)
                .orElseThrow(() -> new RuntimeException("News not found with id: " + newsId));

        String content = payload.get("content");
        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Comment content cannot be empty.");
        }

        Comment comment = new Comment();
        comment.setUser(user);
        comment.setNews(news);
        comment.setContent(content);

        commentRepository.save(comment);

        return ResponseEntity.ok("Comment added successfully!");
    }
}
