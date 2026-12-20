package com.example.smart_learning.course.entity;

import com.example.smart_learning.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
//@Entity 一张表，@Id 是主键，@Column 对列名，Java 字段的类型对应 SQL 类型。项目里 30 多张表都是这么写的。
@Getter
@Setter
@NoArgsConstructor
// 告诉 JPA：这是一个实体类，对应数据库的一张表
@Entity
// 表名
@Table(name = "course")
public class Course extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 255)
    private String subtitle;

    @Column(nullable = false, length = 32)
    private String subject;

    @Column(nullable = false, length = 32)
    private String stage;

    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    @Column(columnDefinition = "LONGTEXT")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;

    @Column(name = "original_price", precision = 10, scale = 2)
    private BigDecimal originalPrice;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal rating = new BigDecimal("5.00");

    @Column(name = "student_count", nullable = false)
    private Integer studentCount = 0;

    @Column(nullable = false, length = 16)
    private String status = "DRAFT";

    @Column(name = "owner_user_id")
    private Long ownerUserId;
}
