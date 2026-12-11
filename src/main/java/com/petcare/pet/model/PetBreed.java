
package com.petcare.pet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "pet_breeds",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_pet_breeds_name_type",
                        columnNames = {"name", "pet_type"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_pet_breeds_pet_type",
                        columnList = "pet_type"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class PetBreed {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "pet_type", nullable = false, length = 20)
    private PetType petType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
