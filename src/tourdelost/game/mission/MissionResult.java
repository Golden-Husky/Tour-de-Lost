package tourdelost.game.mission;

public record MissionResult(Status status, String message) {
    public enum Status {
        ACTIVE, REJECTED, WON, LOST
    }

    public boolean finished() {
        return status == Status.WON || status == Status.LOST;
    }

    public static MissionResult active(String message) {
        return new MissionResult(Status.ACTIVE, message);
    }

    public static MissionResult rejected(String message) {
        return new MissionResult(Status.REJECTED, message);
    }

    public static MissionResult won(String message) {
        return new MissionResult(Status.WON, message);
    }

    public static MissionResult lost(String message) {
        return new MissionResult(Status.LOST, message);
    }
}
