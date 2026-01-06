package com.example.lab3_clean;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
public class SqlController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PostMapping("/execute")
    public String executeSql(@RequestParam String query) {
        String command = query.trim();
        String lowerCommand = command.toLowerCase();

        try {
            // --- КОМАНДИ ДОДАВАННЯ (INSERT) ---

            // 1. Додавання країни
            // Приклад: insert country (name='Туреччина')
            if (lowerCommand.startsWith("insert country")) {
                return handleInsertCountry(command);
            }

            // 2. Додавання курорту
            // Приклад: insert resort (name='Анталія', country_id='1')
            else if (lowerCommand.startsWith("insert resort")) {
                return handleInsertResort(command);
            }

            // 3. Додавання готелю
            // Приклад: insert hotel (name='Rixos', resort_id='1')
            else if (lowerCommand.startsWith("insert hotel")) {
                return handleInsertHotel(command);
            }

            // --- КОМАНДИ ВИДАЛЕННЯ (DELETE) ---

            // Приклад: delete country id='1' або delete hotel id='5'
            else if (lowerCommand.startsWith("delete")) {
                return handleDelete(command);
            }

            // --- ПЕРЕГЛЯД (SELECT) ---
            else if (lowerCommand.startsWith("select")) {
                List<Map<String, Object>> result = jdbcTemplate.queryForList(command);
                return "<h1>Результат запиту:</h1><pre>" + result.toString() + "</pre><br><a href='/'>Назад</a>";
            }

            return "<h1 style='color:red'>Невідома команда.</h1>" +
                    "<p>Спробуйте:</p>" +
                    "<ul>" +
                    "<li>insert country (name='...')</li>" +
                    "<li>insert resort (name='...', country_id='...')</li>" +
                    "<li>insert hotel (name='...', resort_id='...')</li>" +
                    "</ul><br><a href='/'>Назад</a>";

        } catch (Exception e) {
            return "<h1 style='color:red'>Помилка:</h1><p>" + e.getMessage() + "</p><br><a href='/'>Назад</a>";
        }
    }

    // --- Логіка додавання КРАЇНИ ---
    private String handleInsertCountry(String command) {
        // Шукаємо ім'я в лапках
        String name = extractValue(command, "name='([^']*)'");

        if (name == null) return errorParam("name");

        String sql = "INSERT INTO country (name) VALUES (?)";
        jdbcTemplate.update(sql, name);

        return success("Країну додано: " + name);
    }

    // --- Логіка додавання КУРОРТУ ---
    private String handleInsertResort(String command) {
        String name = extractValue(command, "name='([^']*)'");
        String countryId = extractValue(command, "country_id='(\\d+)'");

        if (name == null) return errorParam("name");
        if (countryId == null) return errorParam("country_id");

        String sql = "INSERT INTO resort (name, country_id) VALUES (?, ?)";
        jdbcTemplate.update(sql, name, Integer.parseInt(countryId));

        return success("Курорт додано: " + name + " (ID країни: " + countryId + ")");
    }

    // --- Логіка додавання ГОТЕЛЮ ---
    private String handleInsertHotel(String command) {
        String name = extractValue(command, "name='([^']*)'");
        String resortId = extractValue(command, "resort_id='(\\d+)'");

        if (name == null) return errorParam("name");
        if (resortId == null) return errorParam("resort_id");

        String sql = "INSERT INTO hotel (name, resort_id) VALUES (?, ?)";
        jdbcTemplate.update(sql, name, Integer.parseInt(resortId));

        return success("Готель додано: " + name + " (ID курорту: " + resortId + ")");
    }

    // --- Універсальна логіка видалення ---
    private String handleDelete(String command) {
        // Визначаємо таблицю (country, resort, або hotel)
        String table = "";
        if (command.toLowerCase().contains("country")) table = "country";
        else if (command.toLowerCase().contains("resort")) table = "resort";
        else if (command.toLowerCase().contains("hotel")) table = "hotel";
        else return "<h1 style='color:red'>Помилка! Вкажіть таблицю (country, resort, hotel).</h1><br><a href='/'>Назад</a>";

        // Шукаємо ID: id='1'
        String idStr = extractValue(command, "id='(\\d+)'");

        if (idStr != null) {
            int id = Integer.parseInt(idStr);
            String sql = "DELETE FROM " + table + " WHERE id = ?";
            int rows = jdbcTemplate.update(sql, id);
            return "<h1>Видалено!</h1><p>Таблиця: " + table + ", ID: " + id + "<br>Видалено записів: " + rows + "</p><br><a href='/'>Назад</a>";
        } else {
            return errorParam("id");
        }
    }

    // --- Допоміжні методи ---

    // Метод для витягування даних за регулярним виразом
    private String extractValue(String text, String regex) {
        Pattern p = Pattern.compile(regex);
        Matcher m = p.matcher(text);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    private String success(String message) {
        return "<h1>Успіх!</h1><p>" + message + "</p><br><a href='/'>Назад</a>";
    }

    private String errorParam(String paramName) {
        return "<h1 style='color:red'>Помилка!</h1><p>Не знайдено параметр: " + paramName + "</p><br><a href='/'>Назад</a>";
    }
}