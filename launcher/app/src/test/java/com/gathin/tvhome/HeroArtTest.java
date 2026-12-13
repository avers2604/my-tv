package com.gathin.tvhome;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

import java.util.Random;

public class HeroArtTest {
    @Test
    public void slidingWindowMatchesTheOriginalFiveSamplesAtEdges() {
        Random random = new Random(41);
        for (int width : new int[]{1, 2, 48}) {
            for (int height : new int[]{1, 2, 27}) {
                int[] input = random.ints(width * height).toArray();
                for (boolean horizontal : new boolean[]{true, false}) {
                    int[] actual = new int[input.length];
                    HeroArt.boxBlur(input, actual, width, height, horizontal);
                    assertArrayEquals(reference(input, width, height, horizontal), actual);
                }
            }
        }
    }

    private static int[] reference(int[] input, int width, int height, boolean horizontal) {
        int[] output = new int[input.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int red = 0, green = 0, blue = 0;
                for (int offset = -2; offset <= 2; offset++) {
                    int sampleX = horizontal ? Math.max(0, Math.min(width - 1, x + offset)) : x;
                    int sampleY = horizontal ? y : Math.max(0, Math.min(height - 1, y + offset));
                    int color = input[sampleY * width + sampleX];
                    red += (color >> 16) & 255;
                    green += (color >> 8) & 255;
                    blue += color & 255;
                }
                output[y * width + x] = 0xFF000000 | (red / 5 << 16) | (green / 5 << 8) | blue / 5;
            }
        }
        return output;
    }
}
