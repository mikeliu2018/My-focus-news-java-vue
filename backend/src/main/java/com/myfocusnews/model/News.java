package com.myfocusnews.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "news")
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class News {

    @Id
    private String id;

    private String category;

    @Column(name = "gmdate")
    private String gmdate;

    private String title;

    @Column(length = 1000)
    private String link;

    @Column(columnDefinition = "TEXT")
    private String content;

    private String image;
}
