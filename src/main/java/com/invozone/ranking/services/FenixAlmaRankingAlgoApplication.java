package com.invozone.ranking.services;

import com.invozone.ranking.beans.request.*;
import com.invozone.ranking.beans.response.StudentAllocation;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

import java.util.*;

@Component
public class FenixAlmaRankingAlgoApplication {

    private boolean validatePayload(Stage stage, List<Requirement> requirements, List<Users> users, List<Experience> experiences) {
        if (stage == null || requirements == null || users == null || experiences == null) {
            System.err.println("Payload validation failed: Missing required fields.");
            return false;
        }
        System.out.println("Payload validation passed.");
        return true;
    }

    private Map<Integer, ?> initializeCapacity(String respectCapacity, List<Experience> experiences) {
        return switch (respectCapacity.toLowerCase()) {
            case "experience-and-instructor" -> initializeCapacityForBlocksAndInstructors(experiences);
            case "experience-and-site" -> initializeCapacityForBlocksAndSites(experiences);
            default -> throw new IllegalArgumentException("Invalid respectCapacity: " + respectCapacity);
        };
    }

    public static Map<Integer, Map<Integer, Integer>> createUserCourseExperienceMap(List<Users> usersList) {
        Map<Integer, Map<Integer, Integer>> userCourseExperienceMap = new HashMap<>();

        if (usersList == null || usersList.isEmpty()) {
            return userCourseExperienceMap; // Return an empty map if input is null or empty
        }
        for (Users user : usersList) {
            if (user == null) continue; // Skip null user entries
            int userId = user.getUserid();
            List<CoursePreference> coursePreferences = user.getCoursepreferences();
            if (coursePreferences == null || coursePreferences.isEmpty()) continue; // Skip if no course preferences
            // Add user entry if not already present and populate their course map
            userCourseExperienceMap.putIfAbsent(userId, new HashMap<>());
            Map<Integer, Integer> courseExperienceMap = userCourseExperienceMap.get(userId);
            for (CoursePreference coursePreference : coursePreferences) {
                if (coursePreference == null) continue; // Skip null course preferences
                int courseId = coursePreference.getCourseid();
                int experience = coursePreference.getAmountOfExperience();
                courseExperienceMap.put(courseId, experience);
            }
        }
        return userCourseExperienceMap;
    }

    private Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> initializeCapacityForBlocksAndSites(List<Experience> experiences) {
        Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> capacityMap = new HashMap<>();
        for (Experience experience : experiences) {
            int courseId = experience.getCourseid();
            // Initialize course-level map if not already present
            capacityMap.putIfAbsent(courseId, new HashMap<>());
            Map<Integer, Map<Integer, Map<Integer, Integer>>> courseMap = capacityMap.get(courseId);
            // Initialize experience-level map
            Map<Integer, Map<Integer, Integer>> siteBlockCapacity = new HashMap<>();
            for (Site site : experience.getSites()) {
                Map<Integer, Integer> blockCapacity = new HashMap<>();
                for (Block block : site.getBlocks()) {
                    blockCapacity.put(block.getBlockid(), block.getCapacity());
                }
                siteBlockCapacity.put(site.getSiteid(), blockCapacity);
            }
            // Add site-block capacity under experience
            courseMap.put(experience.getExperienceid(), siteBlockCapacity);
        }
        System.out.println("Course-Experience-Site-Block capacity: " + capacityMap);
        return capacityMap;
    }

    private Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>> initializeCapacityForBlocksAndInstructors(List<Experience> experiences) {
        Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>> capacityMap = new HashMap<>();
        for (Experience experience : experiences) {
            int courseId = experience.getCourseid();
            int experienceId = experience.getExperienceid();

            capacityMap.putIfAbsent(courseId, new HashMap<>());
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> experienceMap = capacityMap.get(courseId);

            experienceMap.putIfAbsent(experienceId, new HashMap<>());
            Map<Integer, Map<Integer, Map<Integer, Integer>>> siteMap = experienceMap.get(experienceId);

            for (Site site : experience.getSites()) {
                int siteId = site.getSiteid();
                siteMap.putIfAbsent(siteId, new HashMap<>());
                Map<Integer, Map<Integer, Integer>> blockMap = siteMap.get(siteId);

                for (Block block : site.getBlocks()) {
                    int blockId = block.getBlockid();
                    int instructorId = block.getInstructorid();
                    int capacity = block.getCapacity();

                    blockMap.putIfAbsent(blockId, new HashMap<>());
                    Map<Integer, Integer> instructorMap = blockMap.get(blockId);

                    instructorMap.put(instructorId, capacity);
                }
            }
        }
        System.out.println("Capacity Map (Experience and Instructor): " + capacityMap);
        return capacityMap;
    }


    public List<StudentAllocation> processPayload(WebhookPayload payload) {
        // Placeholder for the scheduling algorithm
        System.out.println("Starting the scheduling algorithm...");

        System.out.println("payload: " + payload);
        // Step 1: Extract relevant data
        Stage stage = payload.getStage();
        List<Requirement> requirements = stage.getRequirements();
        List<Users> users = stage.getUsers();
        Collections.shuffle(users);
        List<Experience> experiences = stage.getExperiences();
        // Step 2: Validate input
        if (!validatePayload(stage, requirements, users, experiences)) {
            System.err.println("Invalid payload data. Exiting.");
            throw new IllegalArgumentException("invalid payload");
        }
        // Create a Map for quick lookup of courses by courseid
        Map<Integer, Integer> courseExperienceMap = new HashMap<>();
        for (Requirement requirement : requirements) {
            for (Courses course : requirement.getCourses()) {
                courseExperienceMap.put(course.getCourseid(), course.getAmountofexperiences());
            }
        }
// Iterate through users and their course preferences
        for (Users user : users) {
            if (user.getCoursepreferences() == null || user.getCoursepreferences().isEmpty()) {
                user.setCoursepreferences(alotCourse(courseExperienceMap));
            }
            Set<Integer> existingCourseIds = new HashSet<>();
            for (CoursePreference coursePreference : user.getCoursepreferences()) {
                Integer experience = courseExperienceMap.get(coursePreference.getCourseid());
                if (experience != null) {
                    coursePreference.setAmountOfExperience(experience);
                }
                existingCourseIds.add(coursePreference.getCourseid());
            }
            for (Map.Entry<Integer, Integer> entry : courseExperienceMap.entrySet()) {
                int courseId = entry.getKey();
                if (!existingCourseIds.contains(courseId)) {
                    user.getCoursepreferences().add(new CoursePreference(courseId, entry.getValue(), new ArrayList<>()));
                }
            }
        }
        Map<Integer, ?> userExpCapacityMap = createUserCourseExperienceMap(users);
        // Step 3: Initialize capacity map
        Map<Integer, ?> capacityMap = initializeCapacity(stage.getRespectcapacities(), experiences);

        String operation = "";

        for (Requirement requirement : requirements) {
            operation = requirement.getHeaderdata().getMulti();
        }

        List<StudentAllocation> allocations;
             if (stage.getRespectcapacities().equalsIgnoreCase("experience-and-instructor")) {
            allocations = allocatePreferencesForInstructors(users, capacityMap, operation, userExpCapacityMap);
        } else {
            allocations = allocatePreferences(users, capacityMap, operation, userExpCapacityMap);
        }
        return allocations;
    }


    private List<StudentAllocation> allocatePreferencesForInstructors(List<Users> users, Map<Integer, ?> capacityMap, String operation, Map<Integer, ?> courseExperienceMap) {
        List<StudentAllocation> allocations = new ArrayList<>();
        for (Users user : users) {
            int userCousreAllocationSize = user.getCoursepreferences().size();

            for (CoursePreference coursePreference : user.getCoursepreferences()) {
                List<ExperiencePreference> sortedExperiencePreferences = coursePreference.getExperiencepreferences().stream()
                        .sorted(Comparator.comparingInt(ExperiencePreference::getRank))
                        .toList();

                int courseId = coursePreference.getCourseid();

                for (ExperiencePreference experiencePreference : sortedExperiencePreferences) {
                    int experienceId = experiencePreference.getExperienceid();
                    int rankId = experiencePreference.getRank();
                    List<AudiencePreference> sortedAudiencePreferences = experiencePreference.getAudiencepreferences().stream()
                            .sorted(Comparator.comparingInt(AudiencePreference::getRank))
                            .toList();


                    for (AudiencePreference audiencePreference : sortedAudiencePreferences) {
                        Integer blockId = audiencePreference.getBlockid();
                        Integer instructorId = audiencePreference.getInstructorid();
                        Integer siteId = audiencePreference.getSiteid();
                        Integer audiencePrefRankId = audiencePreference.getRank();
                        if (isCapacityAvailableForInstructors(capacityMap, courseId, experienceId, blockId, instructorId, siteId) && isExperienceGreaterThanOrEqualToZero((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid(), coursePreference.getCourseid())) {
                            allocateAndReduceCapacity((Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>>) capacityMap, user, coursePreference, coursePreference.getCourseid(), experienceId, blockId, instructorId, allocations, rankId, siteId, audiencePrefRankId);
                            reduceExperienceForUserAndCourse((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid(), coursePreference.getCourseid());
                            break;
                        }
                    }
                    //TO skip to next user in case of OR and remove anyother entryy of that user from allocation
                    if (operation.equals("|") && !isExperienceGreaterThanOrEqualToZero((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid(), coursePreference.getCourseid())) {
                        int courseID = getRandomCourseWithZeroAllocations((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid());
                        allocations.removeIf(selection -> selection.getUserid() == user.getUserid() && selection.getCourseid() != courseID);
                        break;
                    }

                }
                userCousreAllocationSize--;
                if (operation.equals("|") && userCousreAllocationSize == 0) {
                    // Generate a map of courseid -> occurrences
                    Map<Integer, Map<Integer, Long>> userCourseOccurrences = allocations.stream()
                            .collect(Collectors.groupingBy(
                                    StudentAllocation::getUserid, // Group by userId
                                    Collectors.groupingBy(
                                            StudentAllocation::getCourseid, // Then group by courseId
                                            Collectors.counting() // Count occurrences of each courseId
                                    )
                            ));
                    if (userCourseOccurrences.getOrDefault(user.getUserid(), new HashMap<>()).size() > 1) {
                        Map<Integer, Integer> courseAllocatedToUser = (Map<Integer, Integer>) courseExperienceMap.get(user.getUserid());
                        // Find the course with the minimum allocation
                        Integer courseIdWithMinAllocationsLeft = courseAllocatedToUser.entrySet()
                                .stream()
                                .min(Comparator.comparingInt(Map.Entry::getValue)) // Find the minimum by value
                                .map(Map.Entry::getKey) // Get the key (course ID)
                                .orElse(null); // Handle empty map case
                        allocations.removeIf(selection -> selection.getUserid() == user.getUserid() && selection.getCourseid() != courseIdWithMinAllocationsLeft);
                    }
                }
            }
        }
        if (operation.equals("|"))
            removeCourseAllocation(allocations, (Map<Integer, Map<Integer, Integer>>) courseExperienceMap);
        fallBackForInstructors(users, allocations, operation, capacityMap, (Map<Integer, Map<Integer, Integer>>) courseExperienceMap);
        return allocations;
    }

    public Integer getRandomCourseWithZeroAllocations(
            Map<Integer, Map<Integer, Integer>> courseExperienceMap, int userId) {
        // Check if the userId exists in the map
        if (!courseExperienceMap.containsKey(userId)) {
            return null; // Return null if the userId is not found
        }
        // Get the user's course map and filter for zero allocations
        List<Integer> coursesWithZeroAllocations = courseExperienceMap.get(userId).entrySet().stream()
                .filter(entry -> entry.getValue() == 0) // Check for zero allocations
                .map(Map.Entry::getKey) // Extract courseId
                .toList(); // Collect to a list
        // Return a random courseId from the list
        if (coursesWithZeroAllocations.isEmpty()) {
            return null; // No courses with zero allocations
        }
        Random random = new Random();
        return coursesWithZeroAllocations.get(random.nextInt(coursesWithZeroAllocations.size()));
    }

    public Integer getRandomCourseWithNonZeroAllocations(
            Map<Integer, Map<Integer, Integer>> courseExperienceMap, int userId) {
        // Check if the userId exists in the map
        if (!courseExperienceMap.containsKey(userId)) {
            return null; // Return null if the userId is not found
        }

        // Get the user's course map and filter for zero allocations
        List<Integer> coursesWithZeroAllocations = courseExperienceMap.get(userId).entrySet().stream()
                .filter(entry -> entry.getValue() != 0) // Check for zero allocations
                .map(Map.Entry::getKey) // Extract courseId
                .toList(); // Collect to a list

        // Return a random courseId from the list
        if (coursesWithZeroAllocations.isEmpty()) {
            return null; // No courses with zero allocations
        }

        Random random = new Random();
        return coursesWithZeroAllocations.get(random.nextInt(coursesWithZeroAllocations.size()));
    }

    private void removeCourseAllocation(List<StudentAllocation> allocations, Map<Integer, Map<Integer, Integer>> courseExperienceMap) {
        for (StudentAllocation allocation : allocations) {
            if (courseExperienceMap.containsKey(allocation.getUserid())) {
                Map<Integer, Integer> courses = courseExperienceMap.get(allocation.getUserid());

                // Check if the courseIdToKeep exists, and remove all others
                if (courses.containsKey(allocation.getCourseid())) {
                    int experience = courses.get(allocation.getCourseid());
                    courses.clear(); // Clear all courses
                    courses.put(allocation.getCourseid(), experience); // Retain only the specified course
                } else {
                    // If the courseIdToKeep doesn't exist, remove all courses for this user
                    courses.clear();
                }
            }
        }
    }


    private void allocateAndReduceCapacity(
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>> capacityMap,
            Users user,
            CoursePreference coursePreference,
            Integer courseId,
            Integer experienceId,
            Integer blockId,
            Integer instructorId,
            List<StudentAllocation> allocations,
            int rankId, Integer siteId, Integer audiencePrefRankId) {

        // Fetch the capacity map for the specified course and experience
        Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> experienceMap = capacityMap.getOrDefault(courseId, new HashMap<>());
        Map<Integer, Map<Integer, Map<Integer, Integer>>> siteMap = experienceMap.getOrDefault(experienceId, new HashMap<>());

        // Iterate through sites to find the one with capacity for block and instructor
        for (Map.Entry<Integer, Map<Integer, Map<Integer, Integer>>> siteEntry : siteMap.entrySet()) {
            int currentSiteId = siteEntry.getKey();
            Map<Integer, Map<Integer, Integer>> blockMap = siteEntry.getValue();
            if (blockId == null) {
                if (instructorId != null) {
                    for (Map.Entry<Integer, Map<Integer, Integer>> blocksDetails : blockMap.entrySet()) {
                        int currBlockId = blocksDetails.getKey();
                        Map<Integer, Integer> instructor = blocksDetails.getValue();
                        if (instructor.containsKey(instructorId) && instructor.get(instructorId) > 0) {
                            allocations.add(new StudentAllocation(
                                    user.getUserid(),
                                    coursePreference.getCourseid(),
                                    experienceId,
                                    currBlockId,
                                    currentSiteId,
                                    rankId,
                                    instructorId,
                                    audiencePrefRankId
                            ));
                            reduceCapacity(capacityMap, courseId, experienceId, currBlockId, currentSiteId, instructorId);
                            return;
                        }
                    }
                } else if (siteId != null) {
                    if (currentSiteId == siteId) {
                        for (Map.Entry<Integer, Map<Integer, Integer>> blocksDetails : blockMap.entrySet()) {
                            int currentBlockId = blocksDetails.getKey();
                            Map<Integer, Integer> instructor = blocksDetails.getValue();
                            for (Map.Entry<Integer, Integer> entry : instructor.entrySet()) {
                                if (entry.getValue() > 0) {
                                    allocations.add(new StudentAllocation(
                                            user.getUserid(),
                                            coursePreference.getCourseid(),
                                            experienceId,
                                            currentBlockId,
                                            siteId,
                                            rankId,
                                            entry.getKey(),
                                            audiencePrefRankId
                                    ));
                                    reduceCapacity(capacityMap, courseId, experienceId, currentBlockId, siteId, entry.getKey());
                                    return;
                                }
                            }
                        }
                    }
                }
            } else {
                Map<Integer, Integer> blockDetails = blockMap.getOrDefault(blockId, new HashMap<>());
                if (instructorId != null) {
                    if (blockDetails.getOrDefault(instructorId, 0) > 0) {
                        allocations.add(new StudentAllocation(
                                user.getUserid(),
                                coursePreference.getCourseid(),
                                experienceId,
                                blockId,
                                currentSiteId,
                                rankId,
                                instructorId,
                                audiencePrefRankId
                        ));
                        reduceCapacity(capacityMap, courseId, experienceId, blockId, currentSiteId, instructorId);
                        return;
                    }
                } else if (siteId != null) {
                    if (blockMap.containsKey(blockId) && currentSiteId == siteId) {
                        Map<Integer, Integer> instructorMap = blockMap.getOrDefault(blockId, new HashMap<>());
                        for (Map.Entry<Integer, Integer> instructors : instructorMap.entrySet()) {
                            if (instructors.getValue() > 0) {
                                allocations.add(new StudentAllocation(
                                        user.getUserid(),
                                        coursePreference.getCourseid(),
                                        experienceId,
                                        blockId,
                                        siteId,
                                        rankId,
                                        instructors.getKey(),
                                        audiencePrefRankId
                                ));
                                reduceCapacity(capacityMap, courseId, experienceId, blockId, siteId, instructors.getKey());
                                return;
                            }

                        }
                    }
                }

            }

        }

        // If a site with available capacity is found, proceed with allocation

        System.out.println("No available capacity for block " + blockId + " and instructor " + instructorId);

    }

    private void reduceCapacity(Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>> capacityMap,
                                int courseId,
                                int experienceId,
                                int blockId,
                                int siteId,
                                int instructorId) {

        // Access the capacity map for the given course, experience, site, block, and instructor
        Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> experienceMap = capacityMap.get(courseId);
        if (experienceMap != null) {
            Map<Integer, Map<Integer, Map<Integer, Integer>>> siteMap = experienceMap.get(experienceId);
            if (siteMap != null) {
                Map<Integer, Map<Integer, Integer>> blockMap = siteMap.get(siteId);

                if (blockMap != null) {
                    Map<Integer, Integer> instructorMap = blockMap.get(blockId);
                    if (instructorMap != null) {
                        // Reduce the capacity for the selected instructor
                        instructorMap.put(instructorId, instructorMap.get(instructorId) - 1);
                    }
                }
            }
        }
    }

    private List<CoursePreference> alotCourse(Map<Integer, Integer> courseExperienceMap) {
        List<CoursePreference> coursepreferences = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : courseExperienceMap.entrySet()) {
            coursepreferences.add(new CoursePreference(entry.getKey(), entry.getValue(), new ArrayList<>()));
        }
        return coursepreferences;
    }

    private void reduceNumberOfExperience(Map<Integer, ?> capacityMap, int experienceId, Integer blockId, Integer siteId) {
        if (capacityMap.get(experienceId) instanceof Map) {
            if (blockId != null && siteId == null) {
                // Case: "Blocks only"
                Map<Integer, Integer> blockCapacity = (Map<Integer, Integer>) capacityMap.get(experienceId);
                blockCapacity.put(blockId, blockCapacity.get(blockId) - 1);
            } else if (siteId != null && blockId == null) {
                // Case: "Sites only"
                Map<Integer, Integer> siteCapacity = (Map<Integer, Integer>) capacityMap.get(experienceId);
                siteCapacity.put(siteId, siteCapacity.get(siteId) - 1);
            } else if (siteId != null && blockId != null) {
                // Case: "Blocks and sites"
                Map<Integer, Map<Integer, Integer>> siteBlockCapacity = (Map<Integer, Map<Integer, Integer>>) capacityMap.get(experienceId);
                Map<Integer, Integer> blockCapacity = siteBlockCapacity.get(siteId);
                blockCapacity.put(blockId, blockCapacity.get(blockId) - 1);
            }
        } else if (capacityMap instanceof Map<?, ?>) {
            // Case: "Blocks and instructors" treated as "Blocks only"
            Map<Integer, Map<Integer, Integer>> blockCapacityMap = (Map<Integer, Map<Integer, Integer>>) capacityMap;
            Map<Integer, Integer> blockCapacity = blockCapacityMap.get(experienceId);
            if (blockCapacity != null && blockId != null) {
                blockCapacity.put(blockId, blockCapacity.get(blockId) - 1);
            }
        } else {
            throw new IllegalArgumentException("Invalid capacity map format for experience ID: " + experienceId);
        }
    }

    private void reduceExperienceForUserAndCourse(
            Map<Integer, Map<Integer, Integer>> userCourseExperienceMap,
            int userId,
            int courseId
    ) {
        if (userCourseExperienceMap == null || !userCourseExperienceMap.containsKey(userId)) {
            System.out.println("UserId not found.");
            return;
        }

        Map<Integer, Integer> courseExperienceMap = userCourseExperienceMap.get(userId);

        if (courseExperienceMap == null || !courseExperienceMap.containsKey(courseId)) {
            System.out.println("CourseId not found for the given UserId.");
            return;
        }

        // Reduce experience count for the specified courseId
        courseExperienceMap.compute(courseId, (k, currentExperience) -> Math.max(currentExperience - 1, 0)); // Ensure experience doesn't go below 0
    }

    private boolean isExperienceGreaterThanOrEqualToZero(
            Map<Integer, Map<Integer, Integer>> userCourseExperienceMap,
            int userId,
            int courseId
    ) {
        if (userCourseExperienceMap == null || !userCourseExperienceMap.containsKey(userId)) {
            System.out.println("UserId not found.");
            return false; // UserId doesn't exist
        }

        Map<Integer, Integer> courseExperienceMap = userCourseExperienceMap.get(userId);

        if (courseExperienceMap == null || !courseExperienceMap.containsKey(courseId)) {
            System.out.println("CourseId not found for the given UserId.");
            return false; // CourseId doesn't exist for the given UserId
        }

        // Check the experience count for the specified courseId
        return courseExperienceMap.get(courseId) > 0;
    }

    private void reduceAndAllotCapacity(Map<Integer, ?> capacityMap, int courseId, int experienceId, Integer blockId, Integer siteId, int userId, List<StudentAllocation> allocations, Integer rankId, Integer audiencePrefRankId) {

        // Check if the course exists
        if (!capacityMap.containsKey(courseId)) {
            throw new IllegalArgumentException("Course ID not found: " + courseId);
        }
        Map<Integer, Map<Integer, Map<Integer, Integer>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(courseId);

        // Check if the experience exists under the course
        if (!courseCapacity.containsKey(experienceId)) {
            throw new IllegalArgumentException("Experience ID not found under Course ID " + courseId + ": " + experienceId);
        }
        Map<Integer, Map<Integer, Integer>> experienceCapacity = courseCapacity.get(experienceId);
        if (siteId != null && blockId != null) {
            // Case: Blocks and Sites
            Map<Integer, Integer> blockCapacity = experienceCapacity.get(siteId);
            if (blockCapacity != null && blockCapacity.containsKey(blockId)) {
                if (blockCapacity.get(blockId) > 0) {
                    allocations.add(new StudentAllocation(userId, courseId, experienceId, blockId, siteId, rankId, audiencePrefRankId));
                    blockCapacity.put(blockId, blockCapacity.get(blockId) - 1);
                } else {
                    throw new IllegalArgumentException("No capacity available for Block ID: " + blockId);
                }

            } else {
                throw new IllegalArgumentException("Invalid Block or Site ID for Experience ID: " + experienceId);
            }
        } else if (blockId != null) {
            for (Map.Entry<Integer, Map<Integer, Integer>> sites : experienceCapacity.entrySet()) {
                int sitesId = sites.getKey();
                Map<Integer, Integer> blockMap = sites.getValue();
                if (blockMap.containsKey(blockId)) {
                    if (blockMap.get(blockId) > 0) {
                        allocations.add(new StudentAllocation(userId, courseId, experienceId, blockId, sitesId, rankId, audiencePrefRankId));
                        blockMap.put(blockId, blockMap.get(blockId) - 1);
                    } else {
                        throw new IllegalArgumentException("No capacity available for Block ID: " + blockId);
                    }
                    return;
                }

            }


            throw new IllegalArgumentException("Block ID not found in any site for Experience ID: " + experienceId);
        } else if (siteId != null) {
            // Case: Sites only
            if (experienceCapacity.containsKey(siteId)) {
                Map<Integer, Integer> blockCapacity = experienceCapacity.get(siteId);
                // Reduce from the first block with remaining capacity
                for (Map.Entry<Integer, Integer> entry : blockCapacity.entrySet()) {
                    if (entry.getValue() > 0) {
                        allocations.add(new StudentAllocation(userId, courseId, experienceId, entry.getKey(), siteId, rankId, audiencePrefRankId));
                        blockCapacity.put(entry.getKey(), entry.getValue() - 1);
                        return;
                    }
                }
            } else {
                throw new IllegalArgumentException("Site ID not found for Experience ID: " + experienceId);
            }
        } else {
            throw new IllegalArgumentException("Invalid input: Either blockId or siteId must be provided.");
        }
    }


    private List<StudentAllocation> allocatePreferences(List<Users> users, Map<Integer, ?> capacityMap, String operation, Map<Integer, ?> courseExperienceMap) {
        List<StudentAllocation> allocations = new ArrayList<>();

        for (Users user : users) {
            int userCousreAllocationSize = user.getCoursepreferences().size();

            for (CoursePreference coursePreference : user.getCoursepreferences()) {
                List<ExperiencePreference> sortedExperiencePreferences = coursePreference.getExperiencepreferences().stream()
                        .sorted(Comparator.comparingInt(ExperiencePreference::getRank))
                        .toList();
                int courseId = coursePreference.getCourseid();

                for (ExperiencePreference experiencePreference : sortedExperiencePreferences) {
                    int experienceId = experiencePreference.getExperienceid();
                    int rankId = experiencePreference.getRank();
                    if (null != experiencePreference.getAudiencepreferences() && !experiencePreference.getAudiencepreferences().isEmpty()) {
                        List<AudiencePreference> sortedAudiencePreferences = experiencePreference.getAudiencepreferences().stream()
                                .sorted(Comparator.comparingInt(AudiencePreference::getRank))
                                .toList();

                        for (AudiencePreference audiencePreference : sortedAudiencePreferences) {
                            Integer blockId = audiencePreference.getBlockid();
                            Integer siteId = audiencePreference.getSiteid();
                            Integer audiencePreRankId = audiencePreference.getRank();

                            // Attempt to allocate based on audience preference
                            if (isCapacityAvailable(capacityMap, courseId, experienceId, blockId, siteId) && isExperienceGreaterThanOrEqualToZero((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid(), coursePreference.getCourseid())) {
                                reduceAndAllotCapacity(capacityMap, courseId, experienceId, blockId, siteId, user.getUserid(), allocations, rankId, audiencePreRankId);
                                reduceExperienceForUserAndCourse((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid(), coursePreference.getCourseid());
                                break;
                            }
                        }

                        if (operation.equals("|") && !isExperienceGreaterThanOrEqualToZero((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid(), coursePreference.getCourseid())) {
                            int courseID = getRandomCourseWithZeroAllocations((Map<Integer, Map<Integer, Integer>>) courseExperienceMap, user.getUserid());
                            allocations.removeIf(selection -> selection.getUserid() == user.getUserid() && selection.getCourseid() != courseID);
                            break;
                        }
                    }
                    userCousreAllocationSize--;
                    if (operation.equals("|") && userCousreAllocationSize == 0) {
                        // Generate a map of courseid -> occurrences
                        Map<Integer, Map<Integer, Long>> userCourseOccurrences = allocations.stream()
                                .collect(Collectors.groupingBy(
                                        StudentAllocation::getUserid, // Group by userId
                                        Collectors.groupingBy(
                                                StudentAllocation::getCourseid, // Then group by courseId
                                                Collectors.counting() // Count occurrences of each courseId
                                        )
                                ));
                        if (userCourseOccurrences.getOrDefault(user.getUserid(), new HashMap<>()).size() > 1) {
                            Map<Integer, Integer> courseAllocatedToUser = (Map<Integer, Integer>) courseExperienceMap.get(user.getUserid());
                            // Find the course with the minimum allocation
                            Integer courseIdWithMinAllocationsLeft = courseAllocatedToUser.entrySet()
                                    .stream()
                                    .min(Comparator.comparingInt(Map.Entry::getValue)) // Find the minimum by value
                                    .map(Map.Entry::getKey) // Get the key (course ID)
                                    .orElse(null); // Handle empty map case

                            allocations.removeIf(selection -> selection.getUserid() == user.getUserid() && selection.getCourseid() != courseIdWithMinAllocationsLeft);
                        }
                    }
                }
            }
        }
        if (operation.equals("|"))
            removeCourseAllocation(allocations, (Map<Integer, Map<Integer, Integer>>) courseExperienceMap);

        fallBack(users, allocations, operation, capacityMap, (Map<Integer, Map<Integer, Integer>>) courseExperienceMap);
        System.out.println("UserId: " + allocations);
        return allocations;
    }

    private void fallBack(List<Users> users, List<StudentAllocation> allocations, String operand, Map<Integer, ?> capacityMap, Map<Integer, Map<Integer, Integer>> userCourseExperienceMap) {

        Map<Integer, Map<Integer, Integer>> dummydata = new HashMap<>();
// Step 3: Get the user-course allocation count map
        for (Users user : users) {
            Map<Integer, Integer> orgExpCount = userCourseExperienceMap.get(user.getUserid());
            for (Map.Entry<Integer, Integer> entry : orgExpCount.entrySet()) {
                int course = entry.getKey();
                if (entry.getValue() != 0) {
                    Map<Integer, Integer> remainingExpCount = dummydata.getOrDefault(user.getUserid(), new HashMap<>());
                    remainingExpCount.put(course, entry.getValue());
                    dummydata.put(user.getUserid(), remainingExpCount);

                }
            }
        }
        if (operand.equals("|")) {
            for (Users user : users) {
                Integer courseId = getRandomCourseWithNonZeroAllocations(dummydata, user.getUserid());
                if (courseId != null) {
                    Map<Integer, Integer> courses = dummydata.get(user.getUserid());

                    int allocation = courses.get(courseId); // Get the allocation count
                    courses.clear(); // Clear all courses
                    courses.put(courseId, allocation);
                }
                // Keep only the specified course

            }
        }
        Map<Integer, List<Integer>> userExperienceMap = allocations.stream()
                .collect(Collectors.groupingBy(
                        StudentAllocation::getUserid,
                        Collectors.mapping(StudentAllocation::getExperienceid, Collectors.toList())
                ));

        for (Map.Entry<Integer, Map<Integer, Integer>> userEntry : dummydata.entrySet()) {
            Integer userId = userEntry.getKey();  // The key (userid)
            Map<Integer, Integer> courseMap = userEntry.getValue();  // The value (inner map)
            List<Integer> expLst = userExperienceMap.get(userId);
            System.out.println("UserId: " + userId);

            // Iterating over the inner map (courses)
            for (Map.Entry<Integer, Integer> courseEntry : courseMap.entrySet()) {
                Integer courseId = courseEntry.getKey();  // Course ID
                Integer experienceCount = courseEntry.getValue();  // Experience value for that course
                allocateFallback(capacityMap, userId, courseId, allocations, experienceCount, expLst);

            }
        }


    }

    private void fallBackForInstructors(List<Users> users, List<StudentAllocation> allocations, String operand, Map<Integer, ?> capacityMap, Map<Integer, Map<Integer, Integer>> userCourseExperienceMap) {

        Map<Integer, Map<Integer, Integer>> dummydata = new HashMap<>();
        // Step 3: Get the user-course allocation count map
        for (Users user : users) {
            Map<Integer, Integer> orgExpCount = userCourseExperienceMap.get(user.getUserid());
            for (Map.Entry<Integer, Integer> entry : orgExpCount.entrySet()) {
                int course = entry.getKey();
                //if (operand.equals("|")) {
                if (entry.getValue() != 0) {
                    Map<Integer, Integer> remainingExpCount = dummydata.getOrDefault(user.getUserid(), new HashMap<>());
                    remainingExpCount.put(course, entry.getValue());
                    dummydata.put(user.getUserid(), remainingExpCount);

                }
            }
        }
        if (operand.equals("|")) {
            for (Users user : users) {
                Integer courseId = getRandomCourseWithNonZeroAllocations(dummydata, user.getUserid());
                if (courseId != null) {
                    Map<Integer, Integer> courses = dummydata.get(user.getUserid());

                    int allocation = courses.get(courseId); // Get the allocation count
                    courses.clear(); // Clear all courses
                    courses.put(courseId, allocation);
                }
                // Keep only the specified course

            }
        }
        Map<Integer, List<Integer>> userExperienceMap = allocations.stream()
                .collect(Collectors.groupingBy(
                        StudentAllocation::getUserid,
                        Collectors.mapping(StudentAllocation::getExperienceid, Collectors.toList())
                ));

        for (Map.Entry<Integer, Map<Integer, Integer>> userEntry : dummydata.entrySet()) {
            Integer userId = userEntry.getKey();  // The key (userId)
            Map<Integer, Integer> courseMap = userEntry.getValue();  // The value (inner map)
            List<Integer> expLst = userExperienceMap.get(userId);
            System.out.println("UserId: " + userId);

            // Iterating over the inner map (courses)
            for (Map.Entry<Integer, Integer> courseEntry : courseMap.entrySet()) {
                Integer courseId = courseEntry.getKey();  // Course ID
                Integer experienceCount = courseEntry.getValue();  // Experience value for that course
                allocateFallbackForInstructor(capacityMap, userId, courseId, allocations, experienceCount, expLst);

            }
        }


    }

    private boolean isCapacityAvailable(Map<Integer, ?> capacityMap, int courseId, int experienceId, Integer blockId, Integer siteId) {

        // Check if course exists in the map
        if (!capacityMap.containsKey(courseId)) {
            return false;
        }

        Map<Integer, Map<Integer, Map<Integer, Integer>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(courseId);
        // Check if experience exists under the course
        if (!courseCapacity.containsKey(experienceId)) {
            return false;
        }

        Map<Integer, Map<Integer, Integer>> experienceCapacity = courseCapacity.get(experienceId);
        if (siteId != null && blockId != null) {
            // Case: Blocks and Sites
            return experienceCapacity.getOrDefault(siteId, new HashMap<>()).getOrDefault(blockId, 0) > 0;
        } else if (blockId != null) {
            for (Map<Integer, Integer> blockMap : experienceCapacity.values()) {
                if (blockMap.getOrDefault(blockId, 0) > 0) {
                    return true;
                }
            }
        } else if (siteId != null) {
            // Case: Sites only
            return experienceCapacity.getOrDefault(siteId, new HashMap<>())
                    .values()
                    .stream()
                    .anyMatch(capacity -> capacity > 0);
        }
        return false;
    }


    private boolean isCapacityAvailableForInstructors(Map<Integer, ?> capacityMap, int courseId, int experienceId, Integer blockId, Integer instructorId, Integer siteId) {

        // Check if course exists in the map
        if (!capacityMap.containsKey(courseId)) {
            return false;
        }

        Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>) capacityMap.get(courseId);
        // Check if experience exists under the course
        if (!courseCapacity.containsKey(experienceId)) {
            return false;
        }

        Map<Integer, Map<Integer, Map<Integer, Integer>>> experienceCapacity = courseCapacity.get(experienceId);
        for (Map.Entry<Integer, Map<Integer, Map<Integer, Integer>>> sites : experienceCapacity.entrySet()) {
            int expSiteId = sites.getKey();
            Map<Integer, Map<Integer, Integer>> sitesDetails = sites.getValue();
            //for (Map.Entry<Integer, Map<Integer, Integer>> siteMap : sites.getValue().entrySet()) {
            if (blockId == null) {
                if (instructorId != null) {
                    for (Map.Entry<Integer, Map<Integer, Integer>> blockMap : sitesDetails.entrySet()) {
                        Map<Integer, Integer> instructor = blockMap.getValue();
                        if (instructor.containsKey(instructorId) && instructor.get(instructorId) > 0) {
                            return true;
                        }
                    }
                } else if (siteId != null) {
                    for (Map.Entry<Integer, Map<Integer, Integer>> blockMap : sitesDetails.entrySet()) {
                        Map<Integer, Integer> instructor = blockMap.getValue();
                        for (Map.Entry<Integer, Integer> entry : instructor.entrySet()) {
                            if (entry.getValue() > 0) return true;
                        }
                    }

                }
            } else {
                Map<Integer, Integer> blockMap = sitesDetails.getOrDefault(blockId, new HashMap<>());
                if (instructorId != null) {
                    if (blockMap.getOrDefault(instructorId, 0) > 0) {
                        return true;
                    }
                } else if (siteId != null) {
                    if (sitesDetails.containsKey(blockId) && expSiteId == siteId) {
                        Map<Integer, Integer> instructorMap = sitesDetails.get(blockId);
                        for (Map.Entry<Integer, Integer> instructors : instructorMap.entrySet()) {
                            if (instructors.getValue() > 0) return true;
                        }
                    }
                }

            }
        }

        return false;

    }

    private boolean isAnyCapacityAvailableForInstructor(Map<Integer, ?> capacityMap, int courseId) {
        if (!capacityMap.containsKey(courseId)) {
            return false;
        }
        Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>) capacityMap.get(courseId);
        for (Map.Entry<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> expCap : courseCapacity.entrySet()) {
            for (Map.Entry<Integer, Map<Integer, Map<Integer, Integer>>> siteCapacity : expCap.getValue().entrySet()) {
                for (Map.Entry<Integer, Map<Integer, Integer>> sitesCapacity : siteCapacity.getValue().entrySet()) {
                    for (Map.Entry<Integer, Integer> blockCap : sitesCapacity.getValue().entrySet()) {
                        if (blockCap.getValue() > 0) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean isAnyCapacityAvailableForExperience(Map<Integer, ?> capacityMap, int coureId) {

        Map<Integer, Map<Integer, Map<Integer, Integer>>> experienceMap = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(coureId);
        for (Map.Entry<Integer, ?> expEntry : experienceMap.entrySet()) {
            Map<Integer, Map<Integer, Integer>> siteMap = (Map<Integer, Map<Integer, Integer>>) expEntry.getValue();

            for (Map.Entry<Integer, Map<Integer, Integer>> siteEntry : siteMap.entrySet()) {
                Map<Integer, Integer> courseMap = siteEntry.getValue();


                for (Map.Entry<Integer, Integer> entry : courseMap.entrySet()) {
                    if (entry.getValue() > 0) {
                        return true;
                    }
                }

            }
        }
        return false;
    }

    private void allocateAnyAvailableBlockSite(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst) {
        if (!capacityMap.containsKey(courseId)) {
            throw new IllegalArgumentException("");
        }

        Map<Integer, Map<Integer, Map<Integer, Integer>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(courseId);

        for (Map.Entry<Integer, ?> expEntry : courseCapacity.entrySet()) {
            int experienceId = expEntry.getKey();
            Map<Integer, Map<Integer, Integer>> siteMap = (Map<Integer, Map<Integer, Integer>>) expEntry.getValue();
            boolean flag = false;
            for (Map.Entry<Integer, Map<Integer, Integer>> siteEntry : siteMap.entrySet()) {
                int siteId = siteEntry.getKey();
                Map<Integer, Integer> courseMap = siteEntry.getValue();
                for (Map.Entry<Integer, Integer> blockData : courseMap.entrySet()) {

                    if (blockData.getValue() > 0 & count > 0 && (expLst == null || !expLst.contains(experienceId))) {

                        reduceAndAllotCapacity(capacityMap, courseId, experienceId, blockData.getKey(), siteId, userId, allocations, null, null);

                        count--;
                        flag = true;
                        break;
                    }
                }
                if (flag) break;
            }
        }
    }

    private void allocateAnyAvailableInstructor(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst) {
        if (!capacityMap.containsKey(courseId)) {
            throw new IllegalArgumentException("");
        }
        Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>> experienceMap = (Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>) capacityMap.get(courseId);
        for (Map.Entry<Integer, ?> expEntry : experienceMap.entrySet()) {
            int experienceId = expEntry.getKey();
            boolean flag = false;
            Map<Integer, Map<Integer, Map<Integer, Integer>>> siteMap = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) expEntry.getValue();
            for (Map.Entry<Integer, Map<Integer, Map<Integer, Integer>>> siteEntry : siteMap.entrySet()) {
                int currentSiteId = siteEntry.getKey();
                Map<Integer, Map<Integer, Integer>> blockMap = siteEntry.getValue();

                for (Map.Entry<Integer, Map<Integer, Integer>> block : blockMap.entrySet()) {
                    int blockId = block.getKey();

                    for (Map.Entry<Integer, Integer> instructor : block.getValue().entrySet()) {
                        if (instructor.getValue() > 0 && count > 0 && (expLst == null || !expLst.contains(experienceId))) {
                            allocations.add(new StudentAllocation(
                                    userId,
                                    courseId,
                                    experienceId,
                                    blockId,
                                    currentSiteId,
                                    null,
                                    instructor.getKey(),
                                    null
                            ));
                            reduceCapacity((Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Integer>>>>>) capacityMap, courseId, experienceId, blockId, currentSiteId, instructor.getKey());
                            count--;
                            flag = true;
                            break;
                        }
                    }
                    if (flag) break;
                }
                if (flag) break;
            }
        }

    }

    private void allocateFallback(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst) {

        if (isAnyCapacityAvailableForExperience(capacityMap, courseId)) {
            allocateAnyAvailableBlockSite(capacityMap, userId, courseId, allocations, count, expLst);
            return;
        }

        // If absolutely no capacity is available, handle the fallback gracefully
        allocations.add(new StudentAllocation(userId, courseId, -1, -1, -1, -1, -1)); // Indicates no allocation
    }

    private void allocateFallbackForInstructor(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst) {

        if (isAnyCapacityAvailableForInstructor(capacityMap, courseId)) {
            allocateAnyAvailableInstructor(capacityMap, userId, courseId, allocations, count, expLst);
            return;
        }

        // If absolutely no capacity is available, handle the fallback gracefully
        allocations.add(new StudentAllocation(userId, courseId, -1, -1, -1, -1, -1)); // Indicates no allocation
    }
}
