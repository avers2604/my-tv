package io.github.avers2604.mytv.connect;

/** Leave enough space for multi-line card titles and scaled accessibility text. */
final class ConnectLayoutPolicy {
    private ConnectLayoutPolicy() {}
    static int columns(int widthDp,float fontScale) {
        return widthDp>=600 && Float.isFinite(fontScale) && fontScale>0f && fontScale<=1.3f ? 2 : 1;
    }
}
