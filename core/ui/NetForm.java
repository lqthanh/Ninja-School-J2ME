package core.ui;

import core.app.App;
import core.net.NetSession;
import core.save.Save;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.TextField;

/**
 * Form nhập địa chỉ server (IP:cổng) và tên trước khi chơi mạng (ô nhập chữ của máy, gõ được trên
 * bàn phím số). Giá trị lần trước được nhớ trong bản ghi {@code netcfg}. "Kết nối" thì quay về canvas
 * và kết nối ({@link NetSession#connect}); menu chính chuyển sang màn hình chơi mạng ở frame tới.
 */
public final class NetForm implements CommandListener {
    private static final String RECORD = "netcfg";
    private static final String DEFAULT_ADDRESS = "192.168.1.100:" + NetSession.DEFAULT_PORT;

    private static NetForm instance;
    /** Vừa bấm "Kết nối" (menu chính đọc ở thread game). */
    private static boolean connectRequested;

    private final Form form;
    private final TextField address;
    private final TextField name;
    private final Command connect = new Command("Kết nối", Command.OK, 1);
    private final Command back = new Command("Quay lại", Command.BACK, 2);

    private NetForm(String lastAddress, String lastName) {
        form = new Form("Chơi mạng");
        address = new TextField("Địa chỉ server (IP:cổng)", lastAddress, 64, TextField.ANY);
        name = new TextField("Tên của bạn", lastName, NetSession.MAX_NAME, TextField.ANY);
        form.append(address);
        form.append(name);
        form.addCommand(connect);
        form.addCommand(back);
        form.setCommandListener(this);
    }

    /** Mở form (từ menu chính). */
    public static void open() {
        String lastAddress = DEFAULT_ADDRESS;
        String lastName = "";
        byte[] saved = Save.loadRecord(RECORD);
        if (saved != null) {
            try {
                DataInputStream in = new DataInputStream(new ByteArrayInputStream(saved));
                lastAddress = in.readUTF();
                lastName = in.readUTF();
            } catch (IOException ignored) {
                // Bản ghi hỏng: dùng giá trị mặc định.
            }
        }

        instance = new NetForm(lastAddress, lastName);
        Display.getDisplay(App.midlet).setCurrent(instance.form);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == connect) {
            String a = address.getString();
            String n = name.getString();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            try {
                out.writeUTF(a);
                out.writeUTF(n);
                out.close();
                Save.saveRecord(RECORD, bytes.toByteArray());
            } catch (IOException ignored) {
                // Không nhớ được giá trị: lần sau nhập lại.
            }

            NetSession.connect(a, n);
            connectRequested = true;
        }

        instance = null;
        Display.getDisplay(App.midlet).setCurrent(App.canvas);
    }

    /** Vừa bấm "Kết nối" (xóa cờ). */
    public static boolean takeConnect() {
        if (!connectRequested) {
            return false;
        }

        connectRequested = false;
        return true;
    }
}
