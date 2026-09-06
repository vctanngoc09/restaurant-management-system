package vn.edu.ut.resto.realtime;

public record RealtimeDispatchEvent(

        String destination,

        RealtimeMessage<?> message

) {
}