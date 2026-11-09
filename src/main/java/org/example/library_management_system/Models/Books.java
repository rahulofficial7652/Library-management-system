package org.example.library_management_system.Models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.example.library_management_system.Enums.BookEnums;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "Books")
@Getter
@Setter
public class Books {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    @NotBlank(message = "Book Name is required")
    private String bookTitle;

    @NotBlank(message = "Author Name is required")
    private String authorName;
    private int bookLength;
    private int price;
    private String bookUrl;

    @Enumerated(EnumType.STRING)
    private BookEnums.BookType bookType;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "User_Books",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> users;

    @JoinColumn(name = "category_id")
    @ManyToOne(fetch = FetchType.LAZY)
    Categories category;

    @Column(name = "is_deleted")
    private boolean isDeleted = false; //default delete will false.

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    private LocalDateTime bookPublishDate;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;


}
