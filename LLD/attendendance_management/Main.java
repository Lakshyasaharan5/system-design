import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.lang.*;
import java.util.concurrent.ConcurrentHashMap;
/*
        employee:
            e1 -> 9am - 6pm [12hrs] 12/01/2026

       Shift:
            employee id
            in
            out
            hrs
            date

      Map<date, List<shift>>

      Map<data, Map<emp id, shift>>

      Service:

            Map<emp id, List<Shift>>    e1 : [shift1(2dec,4hrs), shift2(3dec,6hrs)...]

            if emp checksOut and then checksIn again
            then will move prev shift to map
            Map<emp id, Shift> activeShift

            checkIn(emp id):
                will create a shift with today's data
                mark check in time inside the shift
                also check for unusual cases of course like double check in

            checkOut(emp id):
                get the shift for today's date and mark checkout time
                also check if shift was active

            getWorkingHours(start date, end date, emp id):
                retrieve from our map
*/
class Employee {
    int id;
    String name;
    Employee(int id, String name) {
        this.id = id;
        this.name = name;
    }
}

class Shift {
    int empId;
    LocalDateTime checkIn = null;
    LocalDateTime checkOut = null;
    Shift(int empId) {
        this.empId = empId;
        setCheckIn();
    }
    void setCheckIn() {
        this.checkIn = LocalDateTime.now();
    }
    void setCheckOut() {
        this.checkOut = LocalDateTime.now();
    }
    Duration getDuration() {
        return Duration.between(checkIn, checkOut);
    }
}

class AttendanceService {
    Map<Integer, Employee> employees = new ConcurrentHashMap<>();
    Map<Integer, List<Shift>> employeeToShifts = new ConcurrentHashMap<>();
    Map<Integer, Shift> activeShifts = new ConcurrentHashMap<>();
    public void checkIn(int empId) {
        Employee employee = employees.get(empId);
        if (employee == null) {
            throw new IllegalArgumentException("Employee not found");
        }
        synchronized (employee) {
            if (activeShifts.containsKey(empId)) {
                throw new IllegalStateException("Already checked in");
            }
            Shift shift = new Shift(empId);
            employeeToShifts
                    .computeIfAbsent(empId, k -> new ArrayList<>())
                    .add(shift);
            activeShifts.put(empId, shift);
        }
    }
    public void checkOut(int empId) {
        Employee employee = employees.get(empId);
        if (employee == null) {
            throw new IllegalArgumentException("Employee not found");
        }
        synchronized (employee) {
            Shift shift = activeShifts.get(empId);
            if (shift == null) {
                throw new IllegalStateException("No active shift");
            }
            shift.setCheckOut();
            activeShifts.remove(empId);
        }
    }
    /*
            1dec(1pm-4pm), 2dec(9am-6:25pm), 2dec(7am-10pm), (2dec11pm, 3dec5am) 5dec(9am-4pm)....
                                                                    i
            range : 1dec-4dec
     */
    public double getHoursWorked(LocalDateTime start, LocalDateTime end, int empId) {
        double minutes = 0;
        List<Shift> shiftList = employeeToShifts.get(empId);
        if (shiftList == null) {
            return 0;
        }
        for (Shift shift : shiftList) {
            LocalDateTime overlapStart =
                    shift.checkIn.isAfter(start) ? shift.checkIn : start;
            LocalDateTime overlapEnd =
                    shift.checkOut.isBefore(end) ? shift.checkOut : end;
            if (overlapStart.isBefore(overlapEnd)) {
                minutes += Duration.between(overlapStart, overlapEnd).toMinutes();
            }
        }
        return minutes / 60.0;
    }
}

public class Main {
    public static void main(String[] args) {


    }
}
