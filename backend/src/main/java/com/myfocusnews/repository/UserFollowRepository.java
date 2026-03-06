package com.myfocusnews.repository;

import com.myfocusnews.model.UserFollow;
import com.myfocusnews.model.User;
import com.myfocusnews.model.News;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserFollowRepository extends JpaRepository<UserFollow, Long> {
    List<UserFollow> findByUser(User user);
    Optional<UserFollow> findByUserAndNews(User user, News news);
    boolean existsByUserAndNews(User user, News news);
}
