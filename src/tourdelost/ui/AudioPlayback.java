package tourdelost.ui;

interface AudioPlayback {
    AudioPlayback SILENT = new AudioPlayback() {
        @Override public void update(SettingsViewState state) { }
        @Override public void play(Cue cue) { }
        @Override public void playMusic(MusicTrack track) { }
    };

    void update(SettingsViewState state);

    void play(Cue cue);

    void playMusic(MusicTrack track);

    enum Cue {
        STEP("step"), ACTION("action"), SUCCESS("success"), REJECTED("rejected"), HOVER("hover");

        private final String file;

        Cue(String file) {
            this.file = file;
        }

        String file() {
            return file;
        }
    }
}
