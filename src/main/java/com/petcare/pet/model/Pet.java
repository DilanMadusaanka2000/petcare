
package com.petcare.pet.model;

import com.petcare.user.model.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "pets",
        indexes = {
                @Index(
                        name = "idx_pets_owner_user_id",
                        columnList = "owner_user_id"
                )
        },
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_pets_microchip_number",
                        columnNames = "microchip_number"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Pet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "pet_type", nullable = false, length = 20)
    private PetType petType;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PetGender gender = PetGender.UNKNOWN;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "birth_date_estimated", nullable = false)
    private boolean birthDateEstimated = false;

    @Column(length = 100)
    private String color;

    @Column(name = "microchip_number", length = 100)
    private String microchipNumber;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "profile_image_key", length = 500)
    private String profileImageKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PetStatus status = PetStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
