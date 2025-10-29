package brevium.brevium_task;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class Scheduler {
    private final ApiClient api;

    public Scheduler(ApiClient api) {
        this.api = api;
    }

    public void assignAppointments(List<Map<String, Object>> schedule,
                                   List<Map<String, Object>> requests,
                                   boolean dryRun) throws Exception {

        Set<String> usedSlots = new HashSet<>();
        for (Map<String, Object> s : schedule) {
            String slot = s.get("doctorId") + "@" + s.get("appointmentTime");
            usedSlots.add(slot);
        }

        for (Map<String, Object> req : requests) {
            int personId = ((Number) req.get("personId")).intValue();
            boolean isNew = Boolean.TRUE.equals(req.get("isNew"));
            List<Integer> preferredDocs = (List<Integer>) req.get("preferredDocs");
            List<String> preferredDays = (List<String>) req.get("preferredDays");

            ZonedDateTime chosen = null;
            int chosenDoc = -1;

            for (Integer doc : preferredDocs) {
                for (String dayStr : preferredDays) {
                    ZonedDateTime day = ZonedDateTime.parse(dayStr);
                    for (int hour = 8; hour <= 16; hour++) {
                        ZonedDateTime time = day.withHour(hour).truncatedTo(ChronoUnit.HOURS);
                        if (isValid(time, personId, isNew, hour, schedule, usedSlots, doc)) {
                            chosen = time;
                            chosenDoc = doc;
                            break;
                        }
                    }
                    if (chosen != null) break;
                }
                if (chosen != null) break;
            }

            if (chosen == null) {
                System.out.println("[WARN] Could not find slot for person " + personId);
                continue;
            }

            Map<String, Object> appt = new LinkedHashMap<>();
            appt.put("doctorId", chosenDoc);
            appt.put("personId", personId);
            appt.put("appointmentTime", chosen.truncatedTo(ChronoUnit.HOURS));
            appt.put("isNewPatientAppointment", isNew);

            schedule.add(appt);
            usedSlots.add(chosenDoc + "@" + chosen.truncatedTo(ChronoUnit.HOURS));

            if (dryRun) {
                System.out.println("[DRY RUN] WOULD POST -> " + appt);
            } else {
            	//Handling 500 error here
            	try {
            	    api.postAppointment(appt);
            	    System.out.println("[SCHEDULED] " + appt);
            	} catch (RuntimeException e) {
            	    System.err.println("[FAILED] " + appt);
            	    System.err.println("Reason: " + e.getMessage());
            	    // Continue with next appointment
            	}
               
            }
        }
    }

    private boolean isValid(ZonedDateTime time, int personId, boolean isNew, int hour, List<Map<String, Object>> schedule,
            Set<String> usedSlots, int doc) {

    	if (time.getMonthValue() < 11 || time.getMonthValue() > 12) return false;
		if (time.getDayOfWeek() == DayOfWeek.SATURDAY || time.getDayOfWeek() == DayOfWeek.SUNDAY) return false;
		if (hour < 8 || hour > 16) return false;
		if (isNew && !(hour == 15 || hour == 16)) return false;
		if (usedSlots.contains(doc + "@" + time.truncatedTo(ChronoUnit.HOURS))) return false;

		for (Map<String, Object> s : schedule) {
			int pid = ((Number) s.get("personId")).intValue();
			if (pid == personId) {
				Object at = s.get("appointmentTime");
				ZonedDateTime existing = (at instanceof String)
				        ? ZonedDateTime.parse((String) at)
				        : (ZonedDateTime) at;
				
				long days = Math.abs(ChronoUnit.DAYS.between(existing, time));
				if (days < 7) return false;
			}
		}
		return true;
    }

}
