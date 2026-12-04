package tourdelost.ui;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.io.Serial;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

/** คู่มือกลางแบบทีละหน้าสำหรับทุกด่าน */
final class HowToPlayPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;
    private static final List<Slide> SLIDES = List.of(
        new Slide("อ่านโจทย์ของด่าน", "ต้องทำอะไร และใช้ได้เท่าไร",
            "ดูเป้าหมายและข้อจำกัด เช่น พลังงาน งบ หรือจำนวนก้าว"),
        new Slide("ดูทางก่อนเดิน", "คลิกจุดถัดไปที่มีทางเดินเชื่อม",
            "จากจุด A คลิก B ได้ เพราะมีทางเชื่อมตรง จากนั้นจึงเดินต่อไป C"),
        new Slide("ทำตามกติกาของด่าน", "ดูว่าต้องทำอะไรที่จุดไหน",
            "ตัวอย่างภารกิจ ได้แก่ ส่งของ ต่อสายไฟ และวางเส้นทาง"),
        new Slide("เช็กผลแล้วเรียนรู้", "ผ่านด่านแล้วเปิดบทเรียนได้",
            "บทเรียนอธิบายวิธีคิดที่ใช้แก้โจทย์ของด่าน")
    );

    private final JLabel title = label();
    private final JLabel tip = label();
    private final JLabel progress = label();
    private final UiButton back = UiButton.outlinedSecondary("←  กลับเมนู",
        "ย้อนกลับไปหน้าเริ่มเกม", HowToPlayArt.INK);
    private final UiButton previous = UiButton.outlinedSecondary("‹  ก่อนหน้า",
        "ก่อนหน้า", HowToPlayArt.INK);
    private final UiButton next = UiButton.primary("ถัดไป  ›", "ถัดไป");
    private final HowToPlayArt art = new HowToPlayArt();
    private int page;
    private double scale;
    private int originX;
    private int originY;

    HowToPlayPanel(Runnable backAction) {
        setLayout(null);
        getAccessibleContext().setAccessibleName("วิธีเล่น");
        back.addActionListener(event -> backAction.run());
        previous.addActionListener(event -> showPage(page - 1));
        next.addActionListener(event -> {
            if (page == SLIDES.size() - 1) {
                backAction.run();
            } else {
                showPage(page + 1);
            }
        });
        add(back);
        add(title);
        add(tip);
        add(previous);
        add(progress);
        add(next);
        bindPageKey("LEFT", -1);
        bindPageKey("RIGHT", 1);
        reset();
    }

    void reset() {
        showPage(0);
    }

    private void showPage(int index) {
        page = Math.clamp(index, 0, SLIDES.size() - 1);
        Slide slide = SLIDES.get(page);
        title.setText(slide.title());
        tip.setText(slide.tip());
        tip.getAccessibleContext().setAccessibleDescription(slide.description());
        progress.setText((page + 1) + " / " + SLIDES.size());
        previous.setEnabled(page > 0);
        boolean lastPage = page == SLIDES.size() - 1;
        next.setText(lastPage ? "จบวิธีเล่น" : "ถัดไป  ›");
        next.getAccessibleContext().setAccessibleName(lastPage ? "จบวิธีเล่น" : "ถัดไป");
        repaint();
    }

    private void bindPageKey(String key, int step) {
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                showPage(page + step);
            }
        });
    }

    @Override
    public void doLayout() {
        scale = Math.min((double) getWidth() / WIDTH, (double) getHeight() / HEIGHT);
        originX = (getWidth() - px(WIDTH)) / 2;
        originY = (getHeight() - px(HEIGHT)) / 2;
        place(back, 58, 35, 170, 54, 22);
        place(title, 108, 139, 1064, 82, 44);
        place(tip, 108, 219, 1064, 49, 26);
        place(previous, 145, 599, 208, 58, 23);
        place(progress, 570, 599, 140, 54, 23);
        place(next, 927, 599, 208, 58, 23);
    }

    private void place(JComponent component, int x, int y, int width, int height, int fontSize) {
        component.setBounds(originX + px(x), originY + px(y), px(width), px(height));
        component.setFont(UiFonts.create(Font.BOLD, Math.max(1, px(fontSize))));
    }

    private int px(int value) {
        return (int) Math.round(value * scale);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (scale <= 0) {
            return;
        }
        Graphics2D canvas = (Graphics2D) graphics.create();
        try {
            canvas.drawImage(art.backdrop(), 0, 0, getWidth(), getHeight(), null);
            canvas.translate(originX, originY);
            canvas.scale(scale, scale);
            art.paint(canvas, page);
        } finally {
            canvas.dispose();
        }
    }

    private static JLabel label() {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setForeground(HowToPlayArt.INK);
        return label;
    }

    private record Slide(String title, String tip, String description) {
    }
}
