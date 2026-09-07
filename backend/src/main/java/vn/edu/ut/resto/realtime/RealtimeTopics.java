package vn.edu.ut.resto.realtime;

public final class RealtimeTopics {

    private RealtimeTopics() {
    }

    public static final String KITCHEN =
            "/topic/kitchen";

    public static final String WAITER =
            "/topic/waiter";

    public static final String CASHIER =
            "/topic/cashier";

    public static final String TABLES =
            "/topic/tables";

    public static final String MENU =
            "/topic/menu";

    public static final String ADMIN =
            "/topic/admin";

    public static final String PUBLIC_MENU =
            "/topic/public/menu";


    public static final String PUBLIC_TABLE_PREFIX =
            "/topic/public/tables/";


    public static String publicTable(
            String qrToken
    ) {

        if (
                qrToken == null
                        ||
                        qrToken.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "QR token không được để trống."
            );
        }


        return PUBLIC_TABLE_PREFIX
                + qrToken.trim();
    }

    public static boolean isPublicTableTopic(
            String destination
    ) {

        return destination != null
                &&
                destination.startsWith(
                        PUBLIC_TABLE_PREFIX
                )
                &&
                destination.length()
                        > PUBLIC_TABLE_PREFIX.length();
    }

    public static String extractPublicTableToken(
            String destination
    ) {

        if (
                !isPublicTableTopic(
                        destination
                )
        ) {

            return null;
        }


        return destination
                .substring(
                        PUBLIC_TABLE_PREFIX.length()
                )
                .trim();
    }
}