package dev.voicetutor;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

final class Chimes {
    private AudioTrack track;

    void play(int... notes) {
        stop();
        final int rate = 22050, length = rate / 8;
        short[] signal = new short[length * notes.length];
        for (int i = 0; i < signal.length; i++) {
            int n = i % length;
            double envelope = Math.sin(Math.PI * n / length);
            signal[i] =
                    (short)
                            (4200
                                    * envelope
                                    * Math.sin(2 * Math.PI * notes[i / length] * n / rate));
        }
        try {
            track =
                    new AudioTrack.Builder()
                            .setAudioAttributes(
                                    new AudioAttributes.Builder()
                                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                                            .build())
                            .setAudioFormat(
                                    new AudioFormat.Builder()
                                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                            .setSampleRate(rate)
                                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                            .build())
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .setBufferSizeInBytes(signal.length * 2)
                            .build();
            track.write(signal, 0, signal.length);
            track.play();
        } catch (RuntimeException ignored) {
            stop();
        }
    }

    void stop() {
        if (track != null) track.release();
        track = null;
    }
}
