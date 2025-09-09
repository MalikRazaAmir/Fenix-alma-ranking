    package com.invozone.ranking.services;

    import com.invozone.ranking.beans.request.*;
    import com.invozone.ranking.beans.response.StudentAllocation;
    import com.invozone.ranking.utils.ConvertUnixToDate;
    import org.springframework.stereotype.Component;

    import java.time.LocalDate;
    import java.util.*;
    import java.util.stream.Collectors;

    @Component
    public class FenixAlmaRankingAlgoApplicationOp {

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

        private Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> initializeCapacityForBlocksAndSites(List<Experience> experiences) {
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> capacityMap = new HashMap<>();
            for (Experience experience : experiences) {
                int courseId = experience.getCourseid();
                // Initialize course-level map if not already present
                capacityMap.putIfAbsent(courseId, new HashMap<>());
                Map<Integer, Map<Integer, Map<Integer, Block>>> courseMap = capacityMap.get(courseId);
                // Initialize experience-level map
                Map<Integer, Map<Integer, Block>> siteBlockCapacity = new HashMap<>();
                for (Site site : experience.getSites()) {
                    Map<Integer, Block> blockCapacity = new HashMap<>();
                    for (Block block : site.getBlocks()) {
                        blockCapacity.put(block.getBlockid(), block);
                    }
                    siteBlockCapacity.put(site.getSiteid(), blockCapacity);
                }
                // Add site-block capacity under experience
                courseMap.put(experience.getExperienceid(), siteBlockCapacity);
            }
            System.out.println("Course-Experience-Site-Block capacity: " + capacityMap);
            return capacityMap;
        }

        private Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>> initializeCapacityForBlocksAndInstructors(List<Experience> experiences) {
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>> capacityMap = new HashMap<>();
            for (Experience experience : experiences) {
                int courseId = experience.getCourseid();
                int experienceId = experience.getExperienceid();

                capacityMap.putIfAbsent(courseId, new HashMap<>());
                Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> experienceMap = capacityMap.get(courseId);

                experienceMap.putIfAbsent(experienceId, new HashMap<>());
                Map<Integer, Map<Integer, Map<Integer, Block>>> siteMap = experienceMap.get(experienceId);

                for (Site site : experience.getSites()) {
                    int siteId = site.getSiteid();
                    siteMap.putIfAbsent(siteId, new HashMap<>());
                    Map<Integer, Map<Integer, Block>> blockMap = siteMap.get(siteId);

                    for (Block block : site.getBlocks()) {
                        int blockId = block.getBlockid();
                        int instructorId = block.getInstructorid();

                        blockMap.putIfAbsent(blockId, new HashMap<>());
                        Map<Integer, Block> instructorMap = blockMap.get(blockId);

                        instructorMap.put(instructorId, block);
                    }
                }
            }
            System.out.println("Capacity Map (Experience and Instructor): " + capacityMap);
            return capacityMap;
        }
    // this fuction returns 2 maps <courseid, rankid, list<experinces> and <courseid, rankid, experinceid , list(users)>
        public void getListOfRRanks(List<Users> users, Map<Integer, Map<Integer, ArrayList<Integer>>> result,  Map<Integer, Map<Integer,Map<Integer, ArrayList<Users>>>> usersPerRankMap ,Map<Integer,Map<Integer,Map<Integer,Map<Integer,AudiencePreference>>>> userExpRankAudiencePref) {
            Map<Integer,Map<Integer,Map<Integer,Map<Integer,AudiencePreference>>>> userCourseExpRankAudPref = new HashMap<>();

            for (Users user : users) {

                Map<Integer,Map<Integer,Map<Integer,AudiencePreference>>> courseExpRankAudPref = new HashMap<>();
                for (CoursePreference coursePreference : user.getCoursepreferences()) {
                    List<ExperiencePreference> sortedExperiencePreferences = coursePreference.getExperiencepreferences().stream()
                            .sorted(Comparator.comparingInt(ExperiencePreference::getRank))
                            .toList();
                    int courseId = coursePreference.getCourseid();
                    Map<Integer, ArrayList<Integer>> rankIdMap = result.getOrDefault(courseId, new HashMap<>());
                    Map<Integer,Map<Integer, ArrayList<Users>>> rankExperienceUserMap = usersPerRankMap.getOrDefault(courseId, new HashMap<>());

                    Map<Integer,Map<Integer,AudiencePreference>> expRankAudPref = new HashMap<>();
                    for (ExperiencePreference experiencePreference : sortedExperiencePreferences) {

                        Map<Integer, ArrayList<Users>> experienceUserMap= rankExperienceUserMap.getOrDefault(experiencePreference.getRank(), new HashMap<>());
                        ArrayList<Users> userIdMap =experienceUserMap.getOrDefault(experiencePreference.getExperienceid(), new ArrayList<>());

                        if (!userIdMap.contains(user)) {
                            userIdMap.add(user);
                        }
                        experienceUserMap.put(experiencePreference.getExperienceid(), userIdMap);
                        rankExperienceUserMap.put(experiencePreference.getRank(), experienceUserMap);
                        usersPerRankMap.put(courseId, rankExperienceUserMap);


                        ArrayList<Integer> experienceIds = rankIdMap.getOrDefault(experiencePreference.getRank(), new ArrayList<>());
                        if (!experienceIds.contains(experiencePreference.getExperienceid())) {
                            experienceIds.add(experiencePreference.getExperienceid());
                            rankIdMap.put(experiencePreference.getRank(), experienceIds);
                        }
                        result.put(courseId, rankIdMap);
                        Map<Integer,AudiencePreference> rankAudPrefMap = new HashMap<>();
                        for(AudiencePreference audPref : experiencePreference.getAudiencepreferences()){
                            rankAudPrefMap.put(audPref.getRank(),audPref);
                        }
                        expRankAudPref.put(experiencePreference.getExperienceid(),rankAudPrefMap);

                    }
                    courseExpRankAudPref.put(coursePreference.getCourseid(),expRankAudPref);
                }
                userCourseExpRankAudPref.put(user.getUserid(),courseExpRankAudPref);
            }
            userExpRankAudiencePref.putAll(userCourseExpRankAudPref);
        }

        public Integer getMaxExperiencePreferenceRankIdPerCourseId(List<Users> users,int courseId) {

             int maxCount = 0;
            for (Users user : users) {
                for (CoursePreference coursePreference : user.getCoursepreferences()) {
                    List<ExperiencePreference> sortedExperiencePreferences = coursePreference.getExperiencepreferences().stream()
                            .sorted(Comparator.comparingInt(ExperiencePreference::getRank))
                            .toList();
                     if( courseId== coursePreference.getCourseid()){

                         for (ExperiencePreference experiencePreference : sortedExperiencePreferences) {
                             if(maxCount < experiencePreference.getRank()){
                                 maxCount = experiencePreference.getRank();
                             }
                         }
                     }
                }
            }
            return maxCount;
        }

        public Integer getMaxAudiencePreferenceRankIdPerCourseId(List<Users> users,int courseId) {

            int maxCount=0;
            for (Users user : users) {
                for (CoursePreference coursePreference : user.getCoursepreferences()) {
                    List<ExperiencePreference> sortedExperiencePreferences = coursePreference.getExperiencepreferences().stream()
                            .sorted(Comparator.comparingInt(ExperiencePreference::getRank))
                            .toList();
                    if (courseId == coursePreference.getCourseid()) {
                        for (ExperiencePreference experiencePreference : sortedExperiencePreferences) {
                            if (null != experiencePreference.getAudiencepreferences() && !experiencePreference.getAudiencepreferences().isEmpty()) {
                                List<AudiencePreference> sortedAudiencePreferences = experiencePreference.getAudiencepreferences().stream()
                                        .sorted(Comparator.comparingInt(AudiencePreference::getRank))
                                        .toList();
                                for(AudiencePreference audiencePreference : sortedAudiencePreferences) {
                                    if(maxCount < audiencePreference.getRank()){
                                        maxCount = audiencePreference.getRank();
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return maxCount;
        }

        public List<StudentAllocation> processData( List<Users> users, Map<Integer, Map<Integer, ArrayList<Integer>>> result,
                                 Map<Integer, Map<Integer,Map<Integer, ArrayList<Users>>>> usersPerRankMap,
                                 Map<Integer,Map<Integer,Map<Integer,Map<Integer,AudiencePreference>>>> userExpRankAudiencePref,
                                 Map<Integer, ?> capacityMap,
                                 Map<Integer, ?> userCourseExperienceMap,
                                 String operator,
                                 Map<Integer, Integer> courseExperienceMap,
                                 Stage stage) {


            List<StudentAllocation> allocations = new ArrayList<>();

            for (Map.Entry<Integer, Map<Integer, ArrayList<Integer>>> courseRnkExpMap: result.entrySet()) {
                int courseId = courseRnkExpMap.getKey();
                System.out.println("courseId: " + courseId );
                Integer maxAudiencePrefRank = getMaxAudiencePreferenceRankIdPerCourseId(users,courseId);
                int experiencePrefRankSize = getMaxExperiencePreferenceRankIdPerCourseId(users, courseId);// max expereince rankID
                Map<Integer, ArrayList<Integer>> rankExpMap = courseRnkExpMap.getValue();
                for (int i =0; i < experiencePrefRankSize; i++){
                   ArrayList<Integer> experienceList = rankExpMap.get(i+1);
                    System.out.println("rankId: " + (i+1) );
                    for(Integer exp : experienceList){
                        System.out.println("experienceId: " + exp );
                        Map<Integer,Map<Integer, ArrayList<Users>>> rankExpUserMap = usersPerRankMap.get(courseId);
                       if(null!= rankExpUserMap && !rankExpUserMap.isEmpty()){
                           Map<Integer, ArrayList<Users>> ExpUserMap = rankExpUserMap.get(i+1);
                           if(null!= ExpUserMap && !ExpUserMap.isEmpty()){
                               ArrayList<Users> userList = ExpUserMap.get(exp);
                               for (int j=0; j<maxAudiencePrefRank;j++){
                                   for(Users user : userList){
                                       Map<Integer,Map<Integer,Map<Integer,AudiencePreference>>> courseExpRankAudPref = userExpRankAudiencePref.getOrDefault(user.getUserid(),null);
                                       if(null != courseExpRankAudPref){
                                           Map<Integer,Map<Integer,AudiencePreference>> expRankAudPref = courseExpRankAudPref.getOrDefault(courseId,null);
                                           if(null != expRankAudPref){
                                               Map<Integer,AudiencePreference> rankAudPref = expRankAudPref.getOrDefault(exp,null);
                                               if(null != rankAudPref && rankAudPref.containsKey(j+1)&& !isExperienceAlreadyAssignToUser(allocations,user.getUserid(),courseId,exp)){//checks if a user have that particular rankid
                                                   AudiencePreference audiencePreference = rankAudPref.get(j+1);
                                                   System.out.println("audiencePreference :"+ audiencePreference);
                                                   Integer blockId = audiencePreference.getBlockid();
                                                   Integer siteId = audiencePreference.getSiteid();
                                                   Integer audiencePreRankId = audiencePreference.getRank();
                                                   Integer instructorId = audiencePreference.getInstructorid();
                                                   // Attempt to allocate based on audience preference
                                                   if (isExperienceGreaterThanOrEqualToZero((Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap, user.getUserid(), courseId)) {
                                                       if("experience-and-instructor".equals(stage.getRespectcapacities()) ){
                                                           if (allocateAndReduceCapacityForInstructor((Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>>) capacityMap, user, courseId, exp, blockId, instructorId, allocations, i + 1, siteId, audiencePreRankId,user.getScheduledexperiences())) {
                                                               reduceExperienceForUserAndCourse((Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap, user.getUserid(), courseId);
                                                           }

                                                       }else{
                                                           if(reduceAndAllotCapacityV2(capacityMap, courseId, exp, blockId, siteId, user.getUserid(), allocations, i+1, audiencePreRankId,user.getScheduledexperiences())){
                                                               reduceExperienceForUserAndCourse((Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap, user.getUserid(), courseId);
                                                           }
                                                       }

                                                   } else if (!isExperienceGreaterThanOrEqualToZero((Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap, user.getUserid(), courseId) && operator.equals("|")) {
                                                       Integer courseID = getRandomCourseWithZeroAllocations((Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap, user.getUserid());
                                                       if(null != courseID){
                                                           resetCoursesAllotToUser(courseID,user.getUserid(), (Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap,courseExperienceMap);
                                                           allocations.removeIf(selection -> selection.getUserid() == user.getUserid() && selection.getCourseid() != courseID);
                                                       }
                                                   }
                                               }
                                           }
                                       }
                                   }
                               }
                           }
                       }
                   }
                }
            }
            if(operator.equals("|")){
                removeAdditionalAllocationInCaseOfOR(users, allocations, userCourseExperienceMap,courseExperienceMap);
            }
            fallBack(users, allocations, operator, capacityMap, (Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap,stage);
            return allocations;
        }

        private void resetCoursesAllotToUser(Integer courseIdToKeep, int userId, Map<Integer, Map<Integer, Integer>> userCourseExperienceMap, Map<Integer, Integer> experienceMap) {
            if (userCourseExperienceMap == null || !userCourseExperienceMap.containsKey(userId)) {
                System.out.println("UserId not found.");
                return ; // UserId doesn't exist
            }
            Map<Integer, Integer> courseExpMap = (Map<Integer, Integer>) userCourseExperienceMap.get(userId);
            if (courseExpMap == null || !courseExpMap.containsKey(courseIdToKeep)) {
                System.out.println("CourseId not found for the given UserId.");
                return ; // CourseId doesn't exist for the given UserId
            }
            for (Map.Entry<Integer, Integer> entry : courseExpMap.entrySet()) {
                int courseId = entry.getKey();

                // If the course ID is not the one to keep, reset its capacity
                if (courseId != courseIdToKeep) {
                    // Check if the course ID exists in the actuals map
                    if (experienceMap.containsKey(courseId)) {
                        // Update the courseExpMap with the actual capacity
                        courseExpMap.put(courseId, experienceMap.get(courseId));
                    } else {
                        System.out.println("Actual capacity not found for courseId: " + courseId);
                    }
                }
            }
            userCourseExperienceMap.put(userId,courseExpMap);
        }

        private boolean isExperienceAlreadyAssignToUser(List<StudentAllocation> allocations,  int userid, int courseId, Integer exp) {
          return  allocations.stream().anyMatch(studentAllocation -> studentAllocation.getUserid() == userid
                  && studentAllocation.getCourseid() == courseId
                  && studentAllocation.getExperienceid() == exp);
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
            Map<Integer, Map<Integer, ArrayList<Integer>>> rankExperienceListMap = new HashMap<>();
            Map<Integer, Map<Integer,Map<Integer, ArrayList<Users>>>> usersPerRankMap = new HashMap<>();
            Map<Integer,Map<Integer,Map<Integer,Map<Integer,AudiencePreference>>>> userExpRankAudiencePref = new HashMap<>();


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
            new FenixAlmaRankingAlgoApplicationOp().getListOfRRanks( users,rankExperienceListMap , usersPerRankMap ,userExpRankAudiencePref );
            allocations = processData( users,rankExperienceListMap , usersPerRankMap ,userExpRankAudiencePref,capacityMap ,userExpCapacityMap,operation,courseExperienceMap,stage);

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
                             //   allocateAndReduceCapacityForInstructor((Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>>) capacityMap, user, coursePreference.getCourseid(), experienceId, blockId, instructorId, allocations, rankId, siteId, audiencePrefRankId);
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


        private boolean allocateAndReduceCapacityForInstructor(
                Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>> capacityMap,
                Users user,
                Integer courseId,
                Integer experienceId,
                Integer blockId,
                Integer instructorId,
                List<StudentAllocation> allocations,
                int rankId, Integer siteId, Integer audiencePrefRankId,
                List<ScheduledExperience> scheduledexperiences) {

            // Fetch the capacity map for the specified course and experience
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> experienceMap = capacityMap.getOrDefault(courseId, new HashMap<>());
            Map<Integer, Map<Integer, Map<Integer, Block>>> siteMap = experienceMap.getOrDefault(experienceId, new HashMap<>());

            // Iterate through sites to find the one with capacity for block and instructor
            for (Map.Entry<Integer, Map<Integer, Map<Integer, Block>>> siteEntry : siteMap.entrySet()) {
                int currentSiteId = siteEntry.getKey();
                Map<Integer, Map<Integer, Block>> blockMap = siteEntry.getValue();
                if (blockId == null) {
                    if (instructorId != null) {
                        for (Map.Entry<Integer, Map<Integer, Block>> blocksDetails : blockMap.entrySet()) {
                            int currBlockId = blocksDetails.getKey();
                            Map<Integer, Block> instructor = blocksDetails.getValue();
                           if(instructor.containsKey(instructorId)){
                               Block block=instructor.get(instructorId);
                               if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0) {
                                   allocations.add(new StudentAllocation(
                                           user.getUserid(),
                                           courseId,
                                           experienceId,
                                           currBlockId,
                                           currentSiteId,
                                           rankId,
                                           instructorId,
                                           audiencePrefRankId
                                   ));
                                   reduceCapacity(capacityMap, courseId, experienceId, currBlockId, currentSiteId, instructorId);
                                   return true;
                               }else return false;
                           }else return false;

                        }
                    } else if (siteId != null) {
                        if (currentSiteId == siteId) {
                            for (Map.Entry<Integer, Map<Integer, Block>> blocksDetails : blockMap.entrySet()) {
                                int currentBlockId = blocksDetails.getKey();
                                Map<Integer, Block> instructor = blocksDetails.getValue();
                                for (Map.Entry<Integer, Block> entry : instructor.entrySet()) {
                                    Block block = entry.getValue();
                                    if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0) {
                                        allocations.add(new StudentAllocation(
                                                user.getUserid(),
                                                courseId,
                                                experienceId,
                                                currentBlockId,
                                                siteId,
                                                rankId,
                                                entry.getKey(),
                                                audiencePrefRankId
                                        ));
                                        reduceCapacity(capacityMap, courseId, experienceId, currentBlockId, siteId, entry.getKey());
                                        return true;
                                    }else return false;
                                }
                            }
                        }
                    }
                } else {
                    Map<Integer, Block> blockDetails = blockMap.getOrDefault(blockId, new HashMap<>());
                    if (instructorId != null) {
                        if (blockDetails.containsKey(instructorId)) {
                            Block block = blockDetails.get(instructorId);
                            if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0) {
                                allocations.add(new StudentAllocation(
                                        user.getUserid(),
                                        courseId,
                                        experienceId,
                                        blockId,
                                        currentSiteId,
                                        rankId,
                                        instructorId,
                                        audiencePrefRankId
                                ));
                                reduceCapacity(capacityMap, courseId, experienceId, blockId, currentSiteId, instructorId);
                                return true;
                            }else return false;

                        }else return false;
                    } else if (siteId != null) {
                        if (blockMap.containsKey(blockId) && currentSiteId == siteId) {
                            Map<Integer, Block> instructorMap = blockMap.getOrDefault(blockId, new HashMap<>());
                            for (Map.Entry<Integer, Block> instructors : instructorMap.entrySet()) {
                                Block block = instructors.getValue();
                                if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity()> 0) {
                                    allocations.add(new StudentAllocation(
                                            user.getUserid(),
                                            courseId,
                                            experienceId,
                                            blockId,
                                            siteId,
                                            rankId,
                                            instructors.getKey(),
                                            audiencePrefRankId
                                    ));
                                    reduceCapacity(capacityMap, courseId, experienceId, blockId, siteId, instructors.getKey());
                                    return true;
                                }else return false;

                            }
                        }
                    }

                }

            }

            // If a site with available capacity is found, proceed with allocation

            System.out.println("No available capacity for block " + blockId + " and instructor " + instructorId);
            return false;

        }

        private void reduceCapacity(Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>> capacityMap,
                                    int courseId,
                                    int experienceId,
                                    int blockId,
                                    int siteId,
                                    int instructorId) {

            // Access the capacity map for the given course, experience, site, block, and instructor
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> experienceMap = capacityMap.get(courseId);
            if (experienceMap != null) {
                Map<Integer, Map<Integer, Map<Integer, Block>>> siteMap = experienceMap.get(experienceId);
                if (siteMap != null) {
                    Map<Integer, Map<Integer, Block>> blockMap = siteMap.get(siteId);

                    if (blockMap != null) {
                        Map<Integer, Block> instructorMap = blockMap.get(blockId);
                        if (instructorMap != null) {
                            // Reduce the capacity for the selected instructor
                            Block block = instructorMap.get(instructorId);
                            block.setCapacity(block.getCapacity() - 1);
                            instructorMap.put(instructorId, block);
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
                int courseId) {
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
            Map<Integer, Map<Integer, Map<Integer, Block>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Block>>>) capacityMap.get(courseId);

            // Check if the experience exists under the course
            if (!courseCapacity.containsKey(experienceId)) {
                throw new IllegalArgumentException("Experience ID not found under Course ID " + courseId + ": " + experienceId);
            }
            Map<Integer, Map<Integer, Block>> experienceCapacity = courseCapacity.get(experienceId);
            if (siteId != null && blockId != null) {
                // Case: Blocks and Sites
                Map<Integer, Block> blockCapacity = experienceCapacity.get(siteId);
                if (blockCapacity != null && blockCapacity.containsKey(blockId)) {
                    Block block = blockCapacity.get(blockId);
                    if (block.getCapacity() > 0) {
                        allocations.add(new StudentAllocation(userId, courseId, experienceId, blockId, siteId, rankId, audiencePrefRankId));
                        block.setCapacity(block.getCapacity() - 1);
                        blockCapacity.put(blockId, block);
                    } else {
                        throw new IllegalArgumentException("No capacity available for Block ID: " + blockId);
                    }

                } else {
                    throw new IllegalArgumentException("Invalid Block or Site ID for Experience ID: " + experienceId);
                }
            } else if (blockId != null) {
                for (Map.Entry<Integer, Map<Integer, Block>> sites : experienceCapacity.entrySet()) {
                    int sitesId = sites.getKey();
                    Map<Integer, Block> blockMap = sites.getValue();
                    if (blockMap.containsKey(blockId)) {
                        Block block = blockMap.get(blockId);
                        if (block.getCapacity() > 0) {
                            allocations.add(new StudentAllocation(userId, courseId, experienceId, blockId, sitesId, rankId, audiencePrefRankId));
                            block.setCapacity(block.getCapacity() - 1);
                            blockMap.put(blockId, block);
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
                    Map<Integer, Block> blockCapacity = experienceCapacity.get(siteId);
                    // Reduce from the first block with remaining capacity
                    for (Map.Entry<Integer, Block> entry : blockCapacity.entrySet()) {
                        Block block = entry.getValue();
                        if (block.getCapacity() > 0) {
                            allocations.add(new StudentAllocation(userId, courseId, experienceId, entry.getKey(), siteId, rankId, audiencePrefRankId));
                            block.setCapacity(block.getCapacity() - 1);
                            blockCapacity.put(entry.getKey(), block);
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


        private boolean reduceAndAllotCapacityV2(Map<Integer, ?> capacityMap, int courseId, int experienceId, Integer blockId, Integer siteId, int userId, List<StudentAllocation> allocations, Integer rankId, Integer audiencePrefRankId, List<ScheduledExperience> scheduledexperiences) {

            // Check if the course exists
            if (!capacityMap.containsKey(courseId)) {
                return false;
            }
            Map<Integer, Map<Integer, Map<Integer, Block>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Block>>>) capacityMap.get(courseId);

            // Check if the experience exists under the course
            if (!courseCapacity.containsKey(experienceId)) {
                return false;
            }
            Map<Integer, Map<Integer, Block>> experienceCapacity = courseCapacity.get(experienceId);
            if (siteId != null && blockId != null) {
                // Case: Blocks and Sites
                Map<Integer, Block> blockCapacity = experienceCapacity.get(siteId);
                if (blockCapacity != null && blockCapacity.containsKey(blockId)) {
                    Block block  = blockCapacity.get(blockId);
                    if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0) {
                        allocations.add(new StudentAllocation(userId, courseId, experienceId, blockId, siteId, rankId, audiencePrefRankId));
                        block.setCapacity(block.getCapacity()-1);
                        blockCapacity.put(blockId, block);
                        return true;
                    } else {
                        return false;
                    }

                } else {
                    return false;
                }
            } else if (blockId != null) {
                for (Map.Entry<Integer, Map<Integer, Block>> sites : experienceCapacity.entrySet()) {
                    int sitesId = sites.getKey();
                    Map<Integer, Block> blockMap = sites.getValue();
                    if (blockMap.containsKey(blockId)) {
                        Block block = blockMap.get(blockId);
                        if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0) {
                            allocations.add(new StudentAllocation(userId, courseId, experienceId, blockId, sitesId, rankId, audiencePrefRankId));
                            block.setCapacity(block.getCapacity()-1);
                            blockMap.put(blockId, block);
                            return true;
                        } else {
                            return false;
                        }
                    }else{
                        return false;
                    }
                }
            } else if (siteId != null) {
                // Case: Sites only
                if (experienceCapacity.containsKey(siteId)) {
                    Map<Integer, Block> blockCapacity = experienceCapacity.get(siteId);
                    // Reduce from the first block with remaining capacity
                    for (Map.Entry<Integer, Block> entry : blockCapacity.entrySet()) {
                        Block block = entry.getValue();
                        if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0) {
                            allocations.add(new StudentAllocation(userId, courseId, experienceId, entry.getKey(), siteId, rankId, audiencePrefRankId));
                            block.setCapacity(block.getCapacity()-1);
                            blockCapacity.put(entry.getKey(), block);
                            return true;
                        }
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
            return false;
        }

        private boolean areDatesOverlapping(Block block, List<ScheduledExperience> scheduledExperiences, int experienceId) {
            LocalDate startDate = ConvertUnixToDate.convertTimeStampToDate(block.getStartdate());
            LocalDate endDate = ConvertUnixToDate.convertTimeStampToDate(block.getEnddate());
            if(null == scheduledExperiences){
                return false;
            }
            for (ScheduledExperience scheduledExperience : scheduledExperiences) {
                LocalDate schExpStartDate = ConvertUnixToDate.convertTimeStampToDate(scheduledExperience.getStartdate());
                LocalDate schExpEndDate = ConvertUnixToDate.convertTimeStampToDate(scheduledExperience.getEnddate());
                if (experienceId==scheduledExperience.getExperienceid() || (!startDate.isAfter(schExpEndDate) && !endDate.isBefore(schExpStartDate))) {
                    return true;
                }
            }
            return false;
        }



        private void removeAdditionalAllocationInCaseOfOR(List <Users> users ,
                                                          List <StudentAllocation> allocations ,
                                                          Map<Integer, ?> userCourseExperienceMap ,
                                                          Map<Integer, Integer> courseExperienceMap){

            Map<Integer, Map<Integer, Long>> userCourseOccurrences = allocations.stream()
                    .collect(Collectors.groupingBy(
                            StudentAllocation::getUserid, // Group by userId
                            Collectors.groupingBy(
                                    StudentAllocation::getCourseid, // Then group by courseId
                                    Collectors.counting() // Count occurrences of each courseId
                            )
                    ));
            for(Users user : users){
                if (userCourseOccurrences.getOrDefault(user.getUserid(), new HashMap<>()).size() > 1) {
                    Map<Integer, Integer> courseAllocatedToUser = (Map<Integer, Integer>) userCourseExperienceMap.get(user.getUserid());
                    // Find the course with the minimum allocation
                    List<Integer> zeroCapacityCourses = courseAllocatedToUser.entrySet()
                            .stream()
                            .filter(entry -> entry.getValue() == 0) // Check if allocated capacity is 0
                            .map(Map.Entry::getKey) // Get the course IDs
                            .collect(Collectors.toList());

                    if (!zeroCapacityCourses.isEmpty()) {
                        // If there are courses with zero capacity, choose one randomly
                        Random random = new Random();
                        Integer randomZeroCapacityCourseId = zeroCapacityCourses.get(random.nextInt(zeroCapacityCourses.size()));

                        // Remove allocations that do not match the selected course
                        allocations.removeIf(selection -> selection.getUserid() == user.getUserid() && selection.getCourseid() != randomZeroCapacityCourseId);
                        }else {

                        int maxDifference = courseAllocatedToUser.entrySet()
                                .stream()
                                .filter(entry -> courseExperienceMap.containsKey(entry.getKey())) // Ensure the course exists in the actuals map
                                .mapToInt(entry -> courseExperienceMap.get(entry.getKey()) - entry.getValue()) // Calculate the difference
                                .max()
                                .orElse(Integer.MIN_VALUE); // Handle empty map case

                        // Collect all courses with the maximum difference
                        List<Integer> coursesWithMaxDifference = courseAllocatedToUser.entrySet()
                                .stream()
                                .filter(entry -> courseExperienceMap.containsKey(entry.getKey())) // Ensure the course exists in the actuals map
                                .filter(entry -> (courseExperienceMap.get(entry.getKey()) - entry.getValue()) == maxDifference) // Filter by max difference
                                .map(Map.Entry::getKey) // Get the course IDs
                                .collect(Collectors.toList());

                        // Select a random course from the list
                        if (!coursesWithMaxDifference.isEmpty()) {
                            Random random = new Random();
                            Integer randomCourseId = coursesWithMaxDifference.get(random.nextInt(coursesWithMaxDifference.size()));

                            // Remove allocations that do not match the selected course
                            allocations.removeIf(selection -> selection.getUserid() == user.getUserid() && selection.getCourseid() != randomCourseId);
                        }
                    }
                }

            }
                // Generate a map of courseid -> occurrences

                 removeCourseAllocation(allocations, (Map<Integer, Map<Integer, Integer>>) userCourseExperienceMap);
        }

        private void fallBack(List<Users> users, List<StudentAllocation> allocations, String operand, Map<Integer, ?> capacityMap, Map<Integer, Map<Integer, Integer>> userCourseExperienceMap,Stage stage) {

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

            for (Map.Entry<Integer, Map<Integer, Integer>> userEntry : dummydata.entrySet()) {//dummydata userrs yet to assigned
                Integer userId = userEntry.getKey();  // The key (userid)
                Map<Integer, Integer> courseMap = userEntry.getValue();  // The value (inner map)
                List<Integer> expLst = userExperienceMap.getOrDefault(userId,new ArrayList<>());
                System.out.println("UserId: " + userId);

                // Iterating over the inner map (courses)
                for (Map.Entry<Integer, Integer> courseEntry : courseMap.entrySet()) {
                    Integer courseId = courseEntry.getKey();  // Course ID
                    Integer experienceCount = courseEntry.getValue();  // Experience value for that course
                    if("experience-and-instructor".equals(stage.getRespectcapacities()) ){
                        allocateFallbackForInstructor(capacityMap, userId, courseId, allocations, experienceCount, expLst,stage.getPreferredexperiencesonly(),getScheduledExperience(users,userId));

                    }else{
                        allocateFallback(capacityMap, userId, courseId, allocations, experienceCount, expLst, stage.getPreferredexperiencesonly(),getScheduledExperience(users,userId));

                    }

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
                    allocateFallbackForInstructor(capacityMap, userId, courseId, allocations, experienceCount, expLst,0,new ArrayList<ScheduledExperience>() );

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
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>) capacityMap.get(courseId);
            for (Map.Entry<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> expCap : courseCapacity.entrySet()) {
                for (Map.Entry<Integer, Map<Integer, Map<Integer, Block>>> siteCapacity : expCap.getValue().entrySet()) {
                    for (Map.Entry<Integer, Map<Integer, Block>> sitesCapacity : siteCapacity.getValue().entrySet()) {
                        for (Map.Entry<Integer, Block> blockCap : sitesCapacity.getValue().entrySet()) {
                            Block block = blockCap.getValue();
                            if (block.getCapacity() > 0) {
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }

        private boolean isAnyCapacityAvailableForExperience(Map<Integer, ?> capacityMap, int coureId) {

            Map<Integer, Map<Integer, Map<Integer, Block>>> experienceMap = (Map<Integer, Map<Integer, Map<Integer, Block>>>) capacityMap.get(coureId);
            for (Map.Entry<Integer, ?> expEntry : experienceMap.entrySet()) {
                Map<Integer, Map<Integer, Block>> siteMap = (Map<Integer, Map<Integer, Block>>) expEntry.getValue();

                for (Map.Entry<Integer, Map<Integer, Block>> siteEntry : siteMap.entrySet()) {
                    Map<Integer, Block> courseMap = siteEntry.getValue();


                    for (Map.Entry<Integer, Block> entry : courseMap.entrySet()) {
                        Block block = entry.getValue();
                        if (block.getCapacity() > 0) {
                            return true;
                        }
                    }

                }
            }
            return false;
        }

        private void allocateAnyAvailableBlockSite(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst , List<ScheduledExperience> scheduledexperiences) {
            if (!capacityMap.containsKey(courseId)) {
                throw new IllegalArgumentException("");
            }

            Map<Integer, Map<Integer, Map<Integer, Block>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Block>>>) capacityMap.get(courseId);

            for (Map.Entry<Integer, ?> expEntry : courseCapacity.entrySet()) {
                int experienceId = expEntry.getKey();
                Map<Integer, Map<Integer, Block>> siteMap = (Map<Integer, Map<Integer, Block>>) expEntry.getValue();
                boolean flag = false;
                for (Map.Entry<Integer, Map<Integer, Block>> siteEntry : siteMap.entrySet()) {
                    int siteId = siteEntry.getKey();
                    Map<Integer, Block> courseMap = siteEntry.getValue();
                    for (Map.Entry<Integer, Block> blockData : courseMap.entrySet()) {
                        Block block  = blockData.getValue();
                        if (!areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0 & count > 0 && (expLst == null || !expLst.contains(experienceId))) {

                            reduceAndAllotCapacity(capacityMap, courseId, experienceId, blockData.getKey(), siteId, userId, allocations, null, null);
                            expLst.add(experienceId);
                            count--;
                            flag = true;
                            break;
                        }
                    }
                    if (flag) break;
                }
            }
            if(count > 0){
                for (int i = 0 ; i < count ; i++){
                    allocations.add(new StudentAllocation(userId, courseId, -1, -1, -1, -1, -1)); // Indicates no allocation
                }
            }

        }

        private void allocateAnyAvailableInstructor(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst, List<ScheduledExperience> scheduledexperiences) {
            if (!capacityMap.containsKey(courseId)) {
                throw new IllegalArgumentException("");
            }
            Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>> experienceMap = (Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>) capacityMap.get(courseId);
            for (Map.Entry<Integer, ?> expEntry : experienceMap.entrySet()) {
                int experienceId = expEntry.getKey();
                boolean flag = false;
                Map<Integer, Map<Integer, Map<Integer, Block>>> siteMap = (Map<Integer, Map<Integer, Map<Integer, Block>>>) expEntry.getValue();
                for (Map.Entry<Integer, Map<Integer, Map<Integer, Block>>> siteEntry : siteMap.entrySet()) {
                    int currentSiteId = siteEntry.getKey();

                    for (Map.Entry<Integer, Map<Integer, Block>> blockMap : siteEntry.getValue().entrySet()) {
                        int blockId = blockMap.getKey();

                        for (Map.Entry<Integer, Block> instructor : blockMap.getValue().entrySet()) {
                            Block block= instructor.getValue();
                            if ( !areDatesOverlapping(block, scheduledexperiences,experienceId) && block.getCapacity() > 0 && count > 0 && (expLst == null || !expLst.contains(experienceId))) {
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
                                reduceCapacity((Map<Integer, Map<Integer, Map<Integer, Map<Integer, Map<Integer, Block>>>>>) capacityMap, courseId, experienceId, blockId, currentSiteId, instructor.getKey());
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
        private List<ScheduledExperience> getScheduledExperience (List<Users> users , int userId){
            for(Users user : users){
                if(user.getUserid() == userId){
                    return user.getScheduledexperiences();
                }
            }
            return null;
        }
        private void allocateFallback(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst,int preferredexperiencesonly,List<ScheduledExperience> scheduledExperiences) {

            if (preferredexperiencesonly==0 && isAnyCapacityAvailableForExperience(capacityMap, courseId)) {
               // allocateprefFallBack(users,userId,courseId,capacityMap,allocations,count,expLst);
                allocateAnyAvailableBlockSite(capacityMap, userId, courseId, allocations, count, expLst,scheduledExperiences);
                return;
            }
            if(count > 0){
                for (int i = 0 ; i < count ; i++){
                    allocations.add(new StudentAllocation(userId, courseId, -1, -1, -1, -1, -1)); // Indicates no allocation
                }
            }
            // If absolutely no capacity is available, handle the fallback gracefully
        }

        private void allocateFallbackForInstructor(Map<Integer, ?> capacityMap, int userId, int courseId, List<StudentAllocation> allocations, int count, List<Integer> expLst, int preferredexperiencesonly,List<ScheduledExperience> scheduledExperiences) {

            if (preferredexperiencesonly==0 && isAnyCapacityAvailableForInstructor(capacityMap, courseId)) {
                allocateAnyAvailableInstructor(capacityMap, userId, courseId, allocations, count, expLst, scheduledExperiences);
                return;
            }

            // If absolutely no capacity is available, handle the fallback gracefully
            if(count > 0){
                for (int i = 0 ; i < count ; i++){
                    allocations.add(new StudentAllocation(userId, courseId, -1, -1, -1, -1, -1)); // Indicates no allocation
                }
            }        }

        private void allocateprefFallBack(List<Users> users,int userId,int courseId, Map<Integer, ?> capacityMap,List<StudentAllocation> allocations,int count, List<Integer> expLst) {
            Optional<Users> matchedUser = users.stream()
                    .filter(user -> user.getUserid() == userId) // Apply filter condition
                    .findFirst();
            Users user = new Users();
            if(matchedUser.isEmpty()){
                return;
            }else{
                user = matchedUser.get();
            }
            while (count > 0){
                for (CoursePreference coursePreference : user.getCoursepreferences()) {
                    List<ExperiencePreference> sortedExperiencePreferences = coursePreference.getExperiencepreferences().stream()
                            .sorted(Comparator.comparingInt(ExperiencePreference::getRank))
                            .toList();
                    boolean assignBySiteIds = false;
                    for (ExperiencePreference experiencePreference : sortedExperiencePreferences) {
                        int experienceId = experiencePreference.getExperienceid();
                        int rankId = experiencePreference.getRank();
                        if (null != experiencePreference.getAudiencepreferences() && !experiencePreference.getAudiencepreferences().isEmpty()) {
                            List<AudiencePreference> sortedAudiencePreferences = experiencePreference.getAudiencepreferences().stream()
                                    .sorted(Comparator.comparingInt(AudiencePreference::getRank))
                                    .toList();
                            if(expLst != null && !expLst.contains(experienceId)) {
                                if (allocateCapacityBySitePreference(capacityMap, courseId, experienceId, user.getUserid(), allocations, rankId, null, sortedAudiencePreferences)) {
                                    expLst.add(experienceId);
                                    count--;
                                    break;
                                }
                            }
                        }
                    }
                    if(assignBySiteIds){
                        break;
                    }
                    if(allocateCapacityByExperiencePreference(capacityMap,courseId,user.getUserid(),allocations,sortedExperiencePreferences,expLst)){
                        count --;
                        break;
                    }
                    if(allocateCapacityRandomly(capacityMap,courseId,user.getUserid(),allocations,expLst)){
                        count --;
                        break;
                    }
                }
            }
        }

        private boolean allocateCapacityBySitePreference(Map<Integer, ?> capacityMap, int courseId, int desiredExperienceId, int userId, List<StudentAllocation> allocations, Integer rankId, Integer audiencePrefRankId, List<AudiencePreference> sortedAudiencePreferences) {
            Map<Integer, Map<Integer, Map<Integer, Integer>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(courseId);
            Map<Integer, Map<Integer, Integer>> experienceMap =  courseCapacity.get(desiredExperienceId);
            if (experienceMap != null) {
                // Step 2: Check if desired siteId exists
                for(AudiencePreference pref : sortedAudiencePreferences){
                    if(experienceMap.containsKey(pref.getSiteid())){
                        Map<Integer, Integer> blockMap = experienceMap.get(pref.getSiteid());
                        // Step 4: Search for any block in the same site with capacity
                        for (Map.Entry<Integer, Integer> blockEntry : blockMap.entrySet()) {
                            if (blockEntry.getValue() > 0) {
                                allocations.add(new StudentAllocation(userId, courseId, desiredExperienceId, blockEntry.getKey(), pref.getSiteid(), rankId, pref.getRank()));
                                blockMap.put(blockEntry.getKey(), blockMap.get(blockEntry.getKey()) - 1);
                                return true; // Alternative block in same site
                            }
                        }
                    }
                }
            }
            return false;
        }
        private boolean allocateCapacityByExperiencePreference(Map<Integer, ?> capacityMap, int courseId ,int userId, List<StudentAllocation> allocations, List<ExperiencePreference> sortedExperiencePreferences,List<Integer> expLst) {
            Map<Integer, Map<Integer, Map<Integer, Integer>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(courseId);
            for (ExperiencePreference pref : sortedExperiencePreferences) {
                if (courseCapacity.containsKey(pref.getExperienceid())) {
                    Map<Integer, Map<Integer, Integer>> experienceMap = courseCapacity.get(pref.getExperienceid());
                    if (experienceMap != null) {
                        // Step 2: Check if desired siteId exists
                        for (Map.Entry<Integer, Map<Integer, Integer>> siteEntry : experienceMap.entrySet()) {
                            for (Map.Entry<Integer, Integer> blockEntry : siteEntry.getValue().entrySet()) {
                                if (blockEntry.getValue() > 0 && (expLst == null || !expLst.contains(pref.getExperienceid()))) {
                                    allocations.add(new StudentAllocation(userId, courseId, pref.getExperienceid(), blockEntry.getKey(), siteEntry.getKey(), pref.getRank(), null));
                                    siteEntry.getValue().put(blockEntry.getKey(), siteEntry.getValue().get(blockEntry.getKey()) - 1);
                                    expLst.add(pref.getExperienceid());
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
            return false;
        }
        private boolean allocateCapacityRandomly(Map<Integer, ?> capacityMap, int courseId, int userId, List<StudentAllocation> allocations,List<Integer> expLst) {
            Map<Integer, Map<Integer, Map<Integer, Integer>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(courseId);
            for (Map.Entry<Integer, Map<Integer, Map<Integer, Integer>>>experienceEntry :  courseCapacity.entrySet()) {
                for ( Map.Entry<Integer, Map<Integer, Integer>> siteEntry  : experienceEntry.getValue().entrySet()) {
                    for (Map.Entry<Integer, Integer> blockEntry : siteEntry.getValue().entrySet()) {
                        if (blockEntry.getValue() > 0 &&  (expLst == null || !expLst.contains(experienceEntry.getKey()))) {
                            allocations.add(new StudentAllocation(userId, courseId, experienceEntry.getKey(), blockEntry.getKey(), siteEntry.getKey(),null,null));
                            siteEntry.getValue().put(blockEntry.getKey(), siteEntry.getValue().get(blockEntry.getKey()) - 1);
                            expLst.add(experienceEntry.getKey());
                            return true; // Block in any site in any experience
                        }
                    }
                }
            }
            return false;
        }
        private void allocateCapacityToAnyUserPreference(Map<Integer, ?> capacityMap, int courseId, int desiredExperienceId, Integer desiredBlockId, Integer desiredSiteId, int userId, List<StudentAllocation> allocations, Integer rankId, Integer audiencePrefRankId) {
            Map<Integer, Map<Integer, Map<Integer, Integer>>> courseCapacity = (Map<Integer, Map<Integer, Map<Integer, Integer>>>) capacityMap.get(courseId);
            Map<Integer, Map<Integer, Integer>> experienceMap =  courseCapacity.get(desiredExperienceId);
            if (experienceMap != null) {
                // Step 2: Check if desired siteId exists
                Map<Integer, Integer> blockMap = experienceMap.get(desiredSiteId);
                // Step 4: Search for any block in the same site with capacity
                for (Map.Entry<Integer, Integer> blockEntry : blockMap.entrySet()) {
                    if (blockEntry.getValue() > 0) {
                        allocations.add(new StudentAllocation(userId, courseId, desiredExperienceId, blockEntry.getKey(), desiredSiteId, rankId, audiencePrefRankId));
                        blockMap.put(blockEntry.getKey(), blockMap.get(blockEntry.getKey()) - 1);
                        return ; // Alternative block in same site
                    }
                }
                // Step 5: Search in other sites within the same experienceId
                for (Map.Entry<Integer, Map<Integer, Integer>> siteEntry : experienceMap.entrySet()) {
                    if (!siteEntry.getKey().equals(desiredSiteId)) {
                        for (Map.Entry<Integer, Integer> blockEntry : siteEntry.getValue().entrySet()) {
                            if (blockEntry.getValue() > 0) {
                                allocations.add(new StudentAllocation(userId, courseId, desiredExperienceId, blockEntry.getKey(), siteEntry.getKey(), rankId, audiencePrefRankId));
                                siteEntry.getValue().put(blockEntry.getKey(), siteEntry.getValue().get(blockEntry.getKey()) - 1);
                                return ;
                            }
                        }
                    }
                }
            }
            // Step 6: Search in other experiences
            for (Map.Entry<Integer, Map<Integer, Map<Integer, Integer>>>experienceEntry :  courseCapacity.entrySet()) {
                if (!experienceEntry.getKey().equals(desiredExperienceId)) {
                    for ( Map.Entry<Integer, Map<Integer, Integer>> siteEntry  : experienceEntry.getValue().entrySet()) {
                        for (Map.Entry<Integer, Integer> blockEntry : siteEntry.getValue().entrySet()) {
                            if (blockEntry.getValue() > 0) {
                                allocations.add(new StudentAllocation(userId, courseId, experienceEntry.getKey(), blockEntry.getKey(), siteEntry.getKey(), rankId, audiencePrefRankId));
                                siteEntry.getValue().put(blockEntry.getKey(), siteEntry.getValue().get(blockEntry.getKey()) - 1);
                                return ; // Block in any site in any experience
                            }
                        }
                    }
                }
            }
            // Step 7: No block found
            return ;
        }
    }
