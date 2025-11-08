package com.company.drone.config;

import com.company.drone.model.entity.Drone;
import com.company.drone.model.entity.User;
import com.company.drone.model.enums.DroneStatus;
import com.company.drone.model.enums.UserType;
import com.company.drone.repository.DroneRepository;
import com.company.drone.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Seeds the database with initial data for development and testing.
 * <p>
 * Creates:
 * <ul>
 *   <li>One admin user</li>
 *   <li>Two endusers</li>
 *   <li>Three drones (all IDLE)</li>
 * </ul>
 * </p>
 * <p>
 * Note: Passwords are unused for this assessment. Authentication is based on name + type only.
 * </p>
 * <p>
 * Only runs in 'dev' profile. Disable by setting spring.profiles.active to 'prod' or 'test'.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DroneRepository droneRepository;

    @Override
    public void run(String... args) {
        log.info("Starting data seeding...");

        seedUsers();
        seedDrones();

        log.info("Data seeding completed successfully");
    }

    /**
     * Seeds initial users if the users collection is empty.
     */
    private void seedUsers() {
        if (userRepository.count() > 0) {
            log.info("Users already exist, skipping user seeding");
            return;
        }

        log.info("Seeding users...");

        // Admin user
        User admin = new User();
        admin.setName("admin");
        admin.setType(UserType.ADMIN);
        admin.setCreatedAt(Instant.now());
        userRepository.save(admin);
        log.info("Created admin user: {}", admin.getName());

        // Endusers
        User enduser1 = new User();
        enduser1.setName("john-doe");
        enduser1.setType(UserType.ENDUSER);
        enduser1.setCreatedAt(Instant.now());
        userRepository.save(enduser1);
        log.info("Created enduser: {}", enduser1.getName());

        User enduser2 = new User();
        enduser2.setName("jane-smith");
        enduser2.setType(UserType.ENDUSER);
        enduser2.setCreatedAt(Instant.now());
        userRepository.save(enduser2);
        log.info("Created enduser: {}", enduser2.getName());

        // Drone users (for authentication)
        User drone1User = new User();
        drone1User.setName("drone-001");
        drone1User.setType(UserType.DRONE);
        drone1User.setCreatedAt(Instant.now());
        userRepository.save(drone1User);

        User drone2User = new User();
        drone2User.setName("drone-002");
        drone2User.setType(UserType.DRONE);
        drone2User.setCreatedAt(Instant.now());
        userRepository.save(drone2User);

        User drone3User = new User();
        drone3User.setName("drone-003");
        drone3User.setType(UserType.DRONE);
        drone3User.setCreatedAt(Instant.now());
        userRepository.save(drone3User);

        log.info("Successfully seeded {} users", userRepository.count());
    }

    /**
     * Seeds initial drones if the drones collection is empty.
     */
    private void seedDrones() {
        if (droneRepository.count() > 0) {
            log.info("Drones already exist, skipping drone seeding");
            return;
        }

        log.info("Seeding drones...");

        // Drone 1 - Starting in Riyadh
        Drone drone1 = new Drone();
        drone1.setName("drone-001");
        drone1.setStatus(DroneStatus.IDLE);
        drone1.setLatitude(24.7136);  // Riyadh
        drone1.setLongitude(46.6753);
        drone1.setCreatedAt(Instant.now());
        drone1.setUpdatedAt(Instant.now());
        droneRepository.save(drone1);
        log.info("Created drone: {} at ({}, {})", drone1.getName(), drone1.getLatitude(), drone1.getLongitude());

        // Drone 2 - Starting in Jeddah
        Drone drone2 = new Drone();
        drone2.setName("drone-002");
        drone2.setStatus(DroneStatus.IDLE);
        drone2.setLatitude(21.4858);  // Jeddah
        drone2.setLongitude(39.1925);
        drone2.setCreatedAt(Instant.now());
        drone2.setUpdatedAt(Instant.now());
        droneRepository.save(drone2);
        log.info("Created drone: {} at ({}, {})", drone2.getName(), drone2.getLatitude(), drone2.getLongitude());

        // Drone 3 - Starting in Dammam
        Drone drone3 = new Drone();
        drone3.setName("drone-003");
        drone3.setStatus(DroneStatus.IDLE);
        drone3.setLatitude(26.4207);  // Dammam
        drone3.setLongitude(50.0888);
        drone3.setCreatedAt(Instant.now());
        drone3.setUpdatedAt(Instant.now());
        droneRepository.save(drone3);
        log.info("Created drone: {} at ({}, {})", drone3.getName(), drone3.getLatitude(), drone3.getLongitude());

        log.info("Successfully seeded {} drones", droneRepository.count());
    }
}
