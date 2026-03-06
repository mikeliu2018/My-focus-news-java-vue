package com.myfocusnews.controller;

import com.myfocusnews.model.News;
import com.myfocusnews.model.User;
import com.myfocusnews.model.UserFollow;
import com.myfocusnews.repository.NewsRepository;
import com.myfocusnews.repository.UserFollowRepository;
import com.myfocusnews.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/follows")
public class FollowController {

    @Autowired
    UserFollowRepository userFollowRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    NewsRepository newsRepository;

    @GetMapping
    public List<News> getFollowedNews(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with email: " + userDetails.getUsername()));
        
        List<UserFollow> follows = userFollowRepository.findByUser(user);
        return follows.stream().map(UserFollow::getNews).collect(Collectors.toList());
    }

    @PostMapping("/{newsId}")
    public ResponseEntity<?> followNews(@PathVariable String newsId, @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with email: " + userDetails.getUsername()));

        News news = newsRepository.findById(newsId)
                 .orElseThrow(() -> new RuntimeException("News not found with id: " + newsId));

        if (userFollowRepository.existsByUserAndNews(user, news)) {
             return ResponseEntity.badRequest().body("Already followed!");
        }

        UserFollow userFollow = new UserFollow();
        userFollow.setUser(user);
        userFollow.setNews(news);
        userFollowRepository.save(userFollow);

        return ResponseEntity.ok("Followed successfully!");
    }

    @DeleteMapping("/{newsId}")
    public ResponseEntity<?> unfollowNews(@PathVariable String newsId, @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with email: " + userDetails.getUsername()));

        News news = newsRepository.findById(newsId)
                .orElseThrow(() -> new RuntimeException("News not found with id: " + newsId));

        UserFollow userFollow = userFollowRepository.findByUserAndNews(user, news)
                .orElseThrow(() -> new RuntimeException("Follow relationship not found"));

        userFollowRepository.delete(userFollow);

        return ResponseEntity.ok("Unfollowed successfully!");
    }
    
    @GetMapping("/check/{newsId}")
    public ResponseEntity<?> checkFollow(@PathVariable String newsId, @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                 .orElseThrow(() -> new UsernameNotFoundException("User Not Found with email: " + userDetails.getUsername()));
        
        News news = newsRepository.findById(newsId)
                 .orElseThrow(() -> new RuntimeException("News not found with id: " + newsId));
        
        boolean isFollowed = userFollowRepository.existsByUserAndNews(user, news);
        return ResponseEntity.ok(isFollowed);
    }
}
