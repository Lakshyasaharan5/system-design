import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/*
Date-time range -> (12/21/2026-15:00 - 12/21/2026-16:30), (12/21/2026-23:00 - 12/22/2026-01:00)

Room 1 -> capacity, list<booking> sorted by time range
Room 2 -> capacity, list<booking>
Room 3 -> capacity, list<booking>
...

User

Booking (list<user>, time range)

MeetingScheduler:
    book (list<user>, time range): -> Booking
        find a suitable room and book the meeting
        notify users

    modify (Booking, list<user>, time range):
        modify if possible

    cancel (Booking):
        cancel the booking


        -------
      ----

      -------
       ----

      -------
            ----

      -----
     -------
 */

import java.time.LocalDateTime;
import java.util.*;

// ==================== User ====================

class User {
    final int id;
    final String name;

    User(int id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof User)) return false;
        return id == ((User) obj).id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}

// ==================== Booking ====================

class Booking {
    final UUID bookingId;
    List<User> participants;
    LocalDateTime start;
    LocalDateTime end;
    Room room;

    Booking(List<User> participants,
            LocalDateTime start,
            LocalDateTime end,
            Room room) {

        this.bookingId = UUID.randomUUID();
        this.participants = List.copyOf(participants);
        this.start = start;
        this.end = end;
        this.room = room;
    }
}

// ==================== Calendar ====================

class BookingCalendar {

    private final TreeMap<LocalDateTime, Booking> bookings =
            new TreeMap<>();

    boolean isAvailable(LocalDateTime start, LocalDateTime end) {

        var before = bookings.floorEntry(start);
        var after = bookings.ceilingEntry(start);

        if (before != null &&
                overlap(before.getValue(), start, end)) {
            return false;
        }

        if (after != null &&
                overlap(after.getValue(), start, end)) {
            return false;
        }

        return true;
    }

    void addBooking(Booking b) {
        bookings.put(b.start, b);
    }

    void removeBooking(Booking b) {
        bookings.remove(b.start, b);
    }

    private boolean overlap(Booking b,
                            LocalDateTime start,
                            LocalDateTime end) {

        return start.isBefore(b.end) &&
                b.start.isBefore(end);
    }
}

// ==================== Room ====================

class Room {
    final int roomId;
    final int capacity;

    private final BookingCalendar calendar =
            new BookingCalendar();

    Room(int roomId, int capacity) {
        this.roomId = roomId;
        this.capacity = capacity;
    }

    boolean isAvailable(LocalDateTime start, LocalDateTime end) {
        return calendar.isAvailable(start, end);
    }

    void addBooking(Booking b) {
        calendar.addBooking(b);
    }

    void removeBooking(Booking b) {
        calendar.removeBooking(b);
    }
}

// ==================== Room Allocation Strategy ====================

interface RoomAllocationStrategy {

    Room findRoom(List<Room> rooms,
                  int requiredCapacity,
                  LocalDateTime start,
                  LocalDateTime end);
}

// Select the first available suitable room.

class FirstAvailableStrategy implements RoomAllocationStrategy {

    @Override
    public Room findRoom(List<Room> rooms,
                         int requiredCapacity,
                         LocalDateTime start,
                         LocalDateTime end) {

        for (Room r : rooms) {
            if (r.capacity >= requiredCapacity &&
                    r.isAvailable(start, end)) {

                return r;
            }
        }

        return null;
    }
}

// Select the smallest available suitable room.

class BestFitStrategy implements RoomAllocationStrategy {

    @Override
    public Room findRoom(List<Room> rooms,
                         int requiredCapacity,
                         LocalDateTime start,
                         LocalDateTime end) {

        Room best = null;

        for (Room r : rooms) {
            if (r.capacity >= requiredCapacity &&
                    r.isAvailable(start, end)) {

                if (best == null || r.capacity < best.capacity) {
                    best = r;
                }
            }
        }

        return best;
    }
}

// ==================== Notification ====================

interface NotificationService {
    void notifyUsers(List<User> users, String message);
}

class ConsoleNotificationService implements NotificationService {

    @Override
    public void notifyUsers(List<User> users, String message) {

        for (User user : users) {
            System.out.println(user.name + ": " + message);
        }
    }
}

// ==================== Meeting Scheduler ====================

class MeetingScheduler {

    private final Map<UUID, Booking> bookingMap =
            new HashMap<>();

    private final List<Room> rooms =
            new ArrayList<>();

    private final Map<Integer, BookingCalendar> userCalendars =
            new HashMap<>();

    private RoomAllocationStrategy allocationStrategy;

    private final NotificationService notificationService;

    MeetingScheduler(RoomAllocationStrategy allocationStrategy,
                     NotificationService notificationService) {

        this.allocationStrategy = allocationStrategy;
        this.notificationService = notificationService;
    }

    public synchronized void addRoom(Room r) {
        rooms.add(r);
    }

    public synchronized void setAllocationStrategy(
            RoomAllocationStrategy strategy) {

        this.allocationStrategy = strategy;
    }

    // ==================== Book ====================

    public synchronized Booking book(
            List<User> participants,
            LocalDateTime start,
            LocalDateTime end) {

        if (!isValid(participants, start, end)) {
            return null;
        }

        if (!areParticipantsAvailable(participants, start, end)) {
            return null;
        }

        Room room = allocationStrategy.findRoom(
                rooms, participants.size(), start, end
        );

        if (room == null) {
            return null;
        }

        Booking booking = new Booking(
                participants, start, end, room
        );

        addToCalendars(booking);

        bookingMap.put(booking.bookingId, booking);

        notificationService.notifyUsers(
                booking.participants,
                "Meeting booked in room " + room.roomId
        );

        return booking;
    }

    // ==================== Cancel ====================

    public synchronized boolean cancel(UUID bookingId) {

        Booking booking = bookingMap.remove(bookingId);

        if (booking == null) {
            return false;
        }

        removeFromCalendars(booking);

        notificationService.notifyUsers(
                booking.participants,
                "Meeting cancelled: " + bookingId
        );

        return true;
    }

    // ==================== Modify ====================

    public synchronized boolean modify(
            UUID bookingId,
            List<User> participants,
            LocalDateTime start,
            LocalDateTime end) {

        Booking booking = bookingMap.get(bookingId);

        if (booking == null ||
                !isValid(participants, start, end)) {

            return false;
        }

        // Temporarily remove the original booking.
        removeFromCalendars(booking);

        if (!areParticipantsAvailable(participants, start, end)) {

            // Restore original booking.
            addToCalendars(booking);
            return false;
        }

        Room newRoom = allocationStrategy.findRoom(
                rooms, participants.size(), start, end
        );

        if (newRoom == null) {

            // Restore original booking.
            addToCalendars(booking);
            return false;
        }

        List<User> oldParticipants = booking.participants;

        // Update only after confirming availability.
        booking.start = start;
        booking.end = end;
        booking.participants = List.copyOf(participants);
        booking.room = newRoom;

        addToCalendars(booking);

        // Notify removed participants.
        for (User user : oldParticipants) {
            if (!participants.contains(user)) {
                notificationService.notifyUsers(
                        List.of(user),
                        "You have been removed from the meeting."
                );
            }
        }

        notificationService.notifyUsers(
                booking.participants,
                "Meeting modified. Room: " + newRoom.roomId
        );

        return true;
    }

    // ==================== Participant Availability ====================

    private boolean areParticipantsAvailable(
            List<User> participants,
            LocalDateTime start,
            LocalDateTime end) {

        for (User user : participants) {

            BookingCalendar calendar = userCalendars.get(user.id);

            if (calendar != null &&
                    !calendar.isAvailable(start, end)) {

                return false;
            }
        }

        return true;
    }

    // ==================== Calendar Helpers ====================

    private void addToCalendars(Booking booking) {

        booking.room.addBooking(booking);

        for (User user : booking.participants) {

            userCalendars
                    .computeIfAbsent(
                            user.id,
                            id -> new BookingCalendar()
                    )
                    .addBooking(booking);
        }
    }

    private void removeFromCalendars(Booking booking) {

        booking.room.removeBooking(booking);

        for (User user : booking.participants) {

            BookingCalendar calendar = userCalendars.get(user.id);

            if (calendar != null) {
                calendar.removeBooking(booking);
            }
        }
    }

    // ==================== Validation ====================

    private boolean isValid(
            List<User> participants,
            LocalDateTime start,
            LocalDateTime end) {

        if (participants == null ||
                participants.isEmpty() ||
                start == null ||
                end == null ||
                !start.isBefore(end)) {

            return false;
        }

        if (participants.contains(null)) {
            return false;
        }

        // Reject duplicate participants.
        return new HashSet<>(participants).size() ==
                participants.size();
    }
}

// ==================== Main ====================

public class Main {

    public static void main(String[] args) {

        User u1 = new User(1, "Jason");
        User u2 = new User(2, "Alex");
        User u3 = new User(3, "John");
        User u4 = new User(4, "David");

        List<User> participants = Arrays.asList(u1, u2);
        List<User> otherParticipants = Arrays.asList(u3, u4);

        LocalDateTime start1 =
                LocalDateTime.of(2027, 1, 21, 15, 0);

        LocalDateTime end1 =
                LocalDateTime.of(2027, 1, 21, 16, 0);

        LocalDateTime start2 =
                LocalDateTime.of(2027, 1, 22, 15, 0);

        LocalDateTime end2 =
                LocalDateTime.of(2027, 1, 22, 16, 0);

        MeetingScheduler ms = new MeetingScheduler(
                new BestFitStrategy(),
                new ConsoleNotificationService()
        );

        ms.addRoom(new Room(1, 1));
        ms.addRoom(new Room(2, 5));
        ms.addRoom(new Room(3, 10));

        // Test 1: Successful booking
        Booking b1 = ms.book(participants, start1, end1);
        check("Successful booking", b1 != null);

        // Test 2: Best fit allocation
        check("Best fit allocation", b1.room.roomId == 2);

        // Test 3: Participant conflict
        Booking b2 = ms.book(participants, start1, end1);
        check("Participant conflict", b2 == null);

        // Test 4: Same time, different participants
        Booking b3 = ms.book(otherParticipants, start1, end1);
        check("Different participants", b3 != null);
        check("Different room", b3.room.roomId == 3);

        // Test 5: Different day
        Booking b4 = ms.book(participants, start2, end2);
        check("Different day", b4 != null);

        // Test 6: Failed modification
        boolean modified = ms.modify(
                b1.bookingId,
                participants,
                start2,
                end2
        );

        check("Reject conflicting modification", !modified);
        check("Original booking retained", b1.start.equals(start1));

        // Test 7: Cancel booking
        check("Cancellation", ms.cancel(b4.bookingId));

        // Test 8: Successful modification
        modified = ms.modify(
                b1.bookingId,
                participants,
                start2,
                end2
        );

        check("Successful modification", modified);
        check("Booking updated", b1.start.equals(start2));

        // Test 9: Book original time again
        Booking b5 = ms.book(participants, start1, end1);
        check("Original slot released", b5 != null);

        // Test 10: Invalid time range
        check("Invalid time range",
                ms.book(participants, end1, start1) == null);

        // Test 11: Invalid cancellation
        check("Unknown booking",
                !ms.cancel(UUID.randomUUID()));

        System.out.println("\nAll tests passed!");
    }

    private static void check(String testName, boolean condition) {

        if (!condition) {
            throw new AssertionError("FAILED: " + testName);
        }

        System.out.println("PASSED: " + testName);
    }
}
