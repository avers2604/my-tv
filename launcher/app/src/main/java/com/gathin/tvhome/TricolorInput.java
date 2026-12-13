package com.gathin.tvhome;

import android.content.Context;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;

import java.util.ArrayList;
import java.util.List;

/** The physical HDMI port chosen on this TV. CEC child inputs can disappear while a receiver sleeps. */
final class TricolorInput {
    static final String KEY = "tricolor_hdmi_input";
    static final String START_TARGET = "input:tricolor";
    static final String CEC_KEY = "tricolor_cec_device";
    static final String CEC_AUTO = "";
    static final String CEC_USE_PORT = "port";

    private TricolorInput() {
    }

    static List<TvInputInfo> ports(Context context, List<String> sourceMap) {
        List<TvInputInfo> ports = new ArrayList<>();
        TvInputManager manager = context.getSystemService(TvInputManager.class);
        if (manager == null) return ports;
        for (TvInputInfo info : manager.getTvInputList()) {
            if (isPort(context, info, sourceMap)) ports.add(info);
        }
        ports.sort((a, b) -> InputNames.hardwareLabel(context, a)
                .compareToIgnoreCase(InputNames.hardwareLabel(context, b)));
        return ports;
    }

    static TvInputInfo find(Context context, List<String> sourceMap, String id) {
        if (id.isEmpty()) return null;
        TvInputManager manager = context.getSystemService(TvInputManager.class);
        if (manager == null) return null;
        TvInputInfo info = manager.getTvInputInfo(id);
        return isPort(context, info, sourceMap) ? info : null;
    }

    static String label(Context context, TvInputInfo info) {
        String port = InputNames.hardwareLabel(context, info);
        String name = InputNames.tidy(info.loadCustomLabel(context));
        return name != null && !name.equals(port) ? name + " · " + port : port;
    }

    static List<TvInputInfo> cecDevices(Context context, String portId) {
        List<TvInputInfo> devices = new ArrayList<>();
        if (portId.isEmpty()) return devices;
        TvInputManager manager = context.getSystemService(TvInputManager.class);
        if (manager == null) return devices;
        for (TvInputInfo info : manager.getTvInputList()) {
            if (portId.equals(info.getParentId()) && info.isPassthroughInput() && !info.isHidden(context)) {
                devices.add(info);
            }
        }
        return devices;
    }

    static String cecDeviceLabel(Context context, TvInputInfo device) {
        String label = InputNames.tidy(device.loadCustomLabel(context));
        if (label == null) label = InputNames.tidy(device.loadLabel(context));
        return label != null ? label : context.getString(R.string.tricolor_cec_device);
    }

    /** A missing remembered device or an ambiguous automatic choice leaves the physical port available. */
    static String cecTarget(String choice, List<String> devices) {
        if (CEC_AUTO.equals(choice)) return devices.size() == 1 ? devices.get(0) : null;
        return !CEC_USE_PORT.equals(choice) && devices.contains(choice) ? choice : null;
    }

    static TvInputInfo selectedCecDevice(String choice, List<TvInputInfo> devices) {
        List<String> ids = new ArrayList<>(devices.size());
        for (TvInputInfo device : devices) ids.add(device.getId());
        String id = cecTarget(choice, ids);
        if (id == null) return null;
        for (TvInputInfo device : devices) {
            if (id.equals(device.getId())) return device;
        }
        return null;
    }

    private static boolean isPort(Context context, TvInputInfo info, List<String> sourceMap) {
        return info != null && info.getType() == TvInputInfo.TYPE_HDMI && info.isPassthroughInput()
                && info.getParentId() == null && !info.isHidden(context)
                && !Integer.valueOf(-1).equals(InputSources.mapped(sourceMap, info.getId()));
    }
}
