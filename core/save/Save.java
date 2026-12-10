package core.save;

import core.coop.Snapshot;
import javax.microedition.rms.RecordStore;

public final class Save {
    public static int backgroundIndex = 0;

    public static boolean pendingLoad;
    public static boolean pendingSave;

    private Save() {
    }

    public static byte[] loadRecord(String recordName) {
        try {
            RecordStore store = RecordStore.openRecordStore(recordName, false);
            byte[] data = store.getRecord(1);
            store.closeRecordStore();
            return data;
        } catch (Exception ex) {
            return null;
        }
    }

    public static void saveRecord(String recordName, byte[] data) {
        try {
            RecordStore store = RecordStore.openRecordStore(recordName, true);
            if (store.getNumRecords() > 0) {
                store.setRecord(1, data, 0, data.length);
            } else {
                store.addRecord(data, 0, data.length);
            }

            store.closeRecordStore();
        } catch (Exception ignored) {
            // Không ghi được (hết bộ nhớ, ...): bỏ qua, lần lưu này mất (giữ như bản gốc).
        }
    }

    public static void setBackgroundIndex(int backgroundIndex) {
        byte[] data = new byte[1];
        data[0] = (byte) backgroundIndex;
        saveRecord("bg", data);
    }

    public static int getBackgroundIndex() {
        byte[] data = loadRecord("bg");
        return data == null ? 0 : data[0];
    }

    public static void markSaved() {
        byte[] data = new byte[1];
        data[0] = 1;
        saveRecord("saved", data);
    }

    public static boolean isSaved() {
        byte[] data = loadRecord("saved");
        if (data == null) {
            return false;
        }

        return data[0] == 1;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        backgroundIndex = s.i(backgroundIndex);
    }
}
