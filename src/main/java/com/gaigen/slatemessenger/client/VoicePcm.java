package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.VoiceProtocol;

final class VoicePcm {
    private VoicePcm() {}

    static byte[] toWire(byte[] input, int channels) {
        int inputSamples = input.length / (Short.BYTES * channels);
        byte[] pcm = new byte[VoiceProtocol.PCM_BYTES];
        for (int i = 0; i < VoiceProtocol.SAMPLES; i++) {
            int from = i * inputSamples / VoiceProtocol.SAMPLES;
            int to = (i + 1) * inputSamples / VoiceProtocol.SAMPLES;
            int sum = 0;
            for (int frame = from; frame < to; frame++) {
                for (int channel = 0; channel < channels; channel++) {
                    sum += sample(input, frame * channels + channel);
                }
            }
            put(pcm, i, sum / ((to - from) * channels));
        }
        return pcm;
    }

    static void toOutput(byte[] pcm, byte[] output, int channels, int volumePercent) {
        int outputSamples = output.length / (Short.BYTES * channels);
        for (int i = 0; i < outputSamples; i++) {
            int position = i * VoiceProtocol.SAMPLES;
            int index = position / outputSamples;
            int fraction = position % outputSamples;
            int left = sample(pcm, index);
            int right = sample(pcm, Math.min(index + 1, VoiceProtocol.SAMPLES - 1));
            int value = (left + (right - left) * fraction / outputSamples) * volumePercent / 100;
            for (int channel = 0; channel < channels; channel++) put(output, i * channels + channel, value);
        }
    }

    private static short sample(byte[] bytes, int sample) {
        int offset = sample * Short.BYTES;
        return (short) ((bytes[offset] & 0xff) | (bytes[offset + 1] << 8));
    }

    private static void put(byte[] bytes, int sample, int value) {
        int offset = sample * Short.BYTES;
        bytes[offset] = (byte) value;
        bytes[offset + 1] = (byte) (value >> 8);
    }
}
