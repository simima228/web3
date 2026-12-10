package ru.itmo.web3;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.*;
import jakarta.json.Json;
import java.io.*;
import java.util.*;

@Named
@ViewScoped
public class Board implements Serializable {
    @Inject Checks checks;
    @Inject History history;
    @Inject Shapes shapes;
    private List<Shape> versions;
    private Shape current;
    private List<Attempt> rows;
    private String x = "", y = "", r = "", message = "", filterMessage = "";
    private String hit = "", from = "", to = "", order = "new";
    private Long filterShape;
    private int page;
    private long count;
    private Point last;
    private boolean success;

    @PostConstruct
    void init() {
        versions = shapes.all();
        current = versions.get(0);
        refresh();
    }

    private String login() {
        return (String) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("login");
    }

    public void check() {
        try {
            Point point = new Point(number(x), number(y), number(r));
            String json = checks.run(login(), List.of(point), null, null, current.id);
            try (var reader = Json.createReader(new StringReader(json))) {
                success = reader.readArray().getJsonObject(0).getBoolean("hit");
            }
            last = point;
            message = "";
            page = 0;
            refresh();
        } catch (IllegalArgumentException ex) {
            message = "Выберите X, введите −3 < Y < 3 и 2 < R < 5";
        }
    }

    private double number(String value) {
        if (value == null || !value.trim().matches("[+-]?(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)"))
            throw new IllegalArgumentException();
        return Double.parseDouble(value.trim().replace(',', '.'));
    }

    public void refresh() {
        try {
            var result = history.find(login(), filterShape, hit, from, to, order, page);
            rows = result.rows();
            count = result.count();
            filterMessage = "";
        } catch (java.time.DateTimeException ex) {
            filterMessage = "Проверьте даты";
        }
    }

    public void first() { page = 0; refresh(); }
    public void next() { if (isMore()) page++; refresh(); }
    public void previous() { if (page > 0) page--; refresh(); }

    public void view(Attempt row) {
        versions = shapes.all();
        current = versions.stream().filter(s -> s.id == row.shape).findFirst().orElseThrow();
        x = String.valueOf(row.x);
        y = String.valueOf(row.y);
        r = String.valueOf(row.r);
        last = new Point(row.x, row.y, row.r);
        success = row.hit;
        message = "";
    }

    public void latest() {
        versions = shapes.all();
        current = versions.get(0);
        last = null;
        message = "";
    }

    public List<String> getOptions() {
        return List.of("-2.0", "-1.5", "-1.0", "-0.5", "0.0", "0.5", "1.0", "1.5", "2.0");
    }
    public List<Attempt> getRows() { return rows; }
    public List<Shape> getVersions() { return versions; }
    public Shape getCurrent() { return current; }
    public Point getLast() { return last; }
    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public String getFilterMessage() { return filterMessage; }
    public int getPage() { return page; }
    public long getCount() { return count; }
    public boolean isMore() { return (page + 1) * 10L < count; }
    public String getX() { return x; }
    public void setX(String value) { x = value; }
    public String getY() { return y; }
    public void setY(String value) { y = value; }
    public String getR() { return r; }
    public void setR(String value) { r = value; }
    public Long getFilterShape() { return filterShape; }
    public void setFilterShape(Long value) { filterShape = value; }
    public String getHit() { return hit; }
    public void setHit(String value) { hit = value == null ? "" : value; }
    public String getFrom() { return from; }
    public void setFrom(String value) { from = value == null ? "" : value; }
    public String getTo() { return to; }
    public void setTo(String value) { to = value == null ? "" : value; }
    public String getOrder() { return order; }
    public void setOrder(String value) { order = value; }
}
