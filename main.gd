extends Node2D

const VIEW_SIZE := Vector2(720.0, 1280.0)
const MAX_ENEMIES := 5
const INVENTORY_SIZE := 20
const AUTO_ATTACK_INTERVAL := 0.65

var mode := "select"
var selected_class := "warrior"
var class_name_text := "Воин"
var player_pos := Vector2.ZERO
var move_vector := Vector2.ZERO
var player_speed := 230.0
var attack_damage := 34
var attack_range := 145.0
var attack_cooldown := 0.0
var auto_attack_timer := 0.0
var hp := 120.0
var max_hp := 120.0
var level := 1
var xp := 0
var xp_to_next := 40
var gold := 0
var potions := 0
var enemies: Array[Dictionary] = []
var drops: Array[Dictionary] = []
var inventory: Array[Dictionary] = []
var equipped_weapon := "Нет"
var equipped_armor := "Нет"
var joystick_touch := -1
var joystick_center := Vector2(145, 1085)
var joystick_knob := Vector2(145, 1085)
var attack_touch := -1
var spawn_timer := 0.0
var hit_flash := 0.0
var game_over := false
var inventory_open := false
var message := "Выбери героя"
var ui_font: Font

func _ready() -> void:
    randomize()
    ui_font = ThemeDB.fallback_font
    mode = "select"
    set_process(true)
    set_process_input(true)
    queue_redraw()
    call_deferred("queue_redraw")

func _process(delta: float) -> void:
    if mode != "game" or game_over or inventory_open:
        queue_redraw()
        return

    attack_cooldown = maxf(0.0, attack_cooldown - delta)
    auto_attack_timer -= delta
    hit_flash = maxf(0.0, hit_flash - delta)
    spawn_timer -= delta

    if joystick_touch == -1:
        var keyboard_vector := Vector2.ZERO
        keyboard_vector.x = float(Input.is_key_pressed(KEY_D)) - float(Input.is_key_pressed(KEY_A))
        keyboard_vector.y = float(Input.is_key_pressed(KEY_S)) - float(Input.is_key_pressed(KEY_W))
        if keyboard_vector == Vector2.ZERO:
            keyboard_vector = Input.get_vector("ui_left", "ui_right", "ui_up", "ui_down")
        move_vector = keyboard_vector.normalized()

    if move_vector.length() > 0.08:
        player_pos += move_vector.normalized() * player_speed * delta

    if auto_attack_timer <= 0.0:
        _auto_attack()
        auto_attack_timer = AUTO_ATTACK_INTERVAL

    for i in range(enemies.size() - 1, -1, -1):
        var enemy: Dictionary = enemies[i]
        var enemy_pos: Vector2 = enemy["pos"]
        var toward := player_pos - enemy_pos
        var distance := toward.length()
        if distance > 42.0:
            enemy_pos += toward.normalized() * float(enemy["speed"]) * delta
            enemy["pos"] = enemy_pos
        enemy["attack_timer"] = maxf(0.0, float(enemy["attack_timer"]) - delta)
        enemy["flash"] = maxf(0.0, float(enemy["flash"]) - delta)
        if distance < 52.0 and float(enemy["attack_timer"]) <= 0.0:
            hp -= float(enemy["damage"])
            enemy["attack_timer"] = 1.0
            hit_flash = 0.18
            if hp <= 0.0:
                hp = 0.0
                game_over = true
                message = "Герой пал. Нажми «Заново»."
        enemies[i] = enemy

    for i in range(drops.size() - 1, -1, -1):
        var drop: Dictionary = drops[i]
        if player_pos.distance_to(drop["pos"]) < 54.0:
            _pickup_drop(drop)
            drops.remove_at(i)

    if spawn_timer <= 0.0 and enemies.size() < MAX_ENEMIES:
        var angle := randf() * TAU
        var spawn_pos := player_pos + Vector2(cos(angle), sin(angle)) * randf_range(420.0, 560.0)
        _spawn_enemy(spawn_pos)
        spawn_timer = 4.0

    queue_redraw()

func _input(event: InputEvent) -> void:
    if event is InputEventScreenTouch:
        if event.pressed:
            _touch_pressed(event.index, event.position)
        else:
            _touch_released(event.index)
    elif event is InputEventScreenDrag:
        if event.index == joystick_touch:
            _update_joystick(event.position)
    elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
        if event.pressed:
            _touch_pressed(99, event.position)
        else:
            _touch_released(99)
    elif event is InputEventMouseMotion and joystick_touch == 99 and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
        _update_joystick(event.position)
    elif event is InputEventKey and event.pressed and not event.echo:
        if event.keycode == KEY_SPACE and mode == "game" and not inventory_open:
            _attack()
        elif event.keycode == KEY_I and mode == "game":
            inventory_open = not inventory_open
        elif event.keycode == KEY_ESCAPE and inventory_open:
            inventory_open = false
        elif event.keycode == KEY_R and game_over:
            _restart()

func _touch_pressed(index: int, pos: Vector2) -> void:
    if mode == "select":
        if pos.y > 540.0 and pos.y < 1030.0:
            if pos.x < 250.0:
                _start_game("warrior")
            elif pos.x < 490.0:
                _start_game("mage")
            else:
                _start_game("archer")
        return

    if game_over:
        if Rect2(205, 680, 310, 100).has_point(pos):
            mode = "select"
            game_over = false
        return

    if inventory_open:
        if Rect2(28, 230, 664, 790).has_point(pos):
            var col := int((pos.x - 48.0) / 126.0)
            var row := int((pos.y - 340.0) / 126.0)
            var slot := row * 5 + col
            if col >= 0 and col < 5 and row >= 0 and row < 4 and slot < inventory.size():
                _use_inventory_item(slot)
            else:
                inventory_open = false
        else:
            inventory_open = false
        return

    if Rect2(575, 28, 120, 115).has_point(pos):
        inventory_open = true
        return

    if pos.x < 360.0 and pos.y > 820.0 and joystick_touch == -1:
        joystick_touch = index
        joystick_center = Vector2(145, 1085)
        _update_joystick(pos)
    elif pos.x > 430.0 and pos.y > 850.0:
        attack_touch = index
        _attack()

func _touch_released(index: int) -> void:
    if index == joystick_touch:
        joystick_touch = -1
        move_vector = Vector2.ZERO
        joystick_knob = joystick_center
    if index == attack_touch:
        attack_touch = -1

func _update_joystick(pos: Vector2) -> void:
    var offset := pos - joystick_center
    if offset.length() > 76.0:
        offset = offset.normalized() * 76.0
    joystick_knob = joystick_center + offset
    move_vector = offset / 76.0

func _start_game(hero_class: String) -> void:
    selected_class = hero_class
    match hero_class:
        "warrior":
            class_name_text = "Воин"
            player_speed = 220.0
            attack_damage = 38
            attack_range = 150.0
            max_hp = 160.0
        "mage":
            class_name_text = "Маг"
            player_speed = 235.0
            attack_damage = 34
            attack_range = 255.0
            max_hp = 105.0
        "archer":
            class_name_text = "Лучник"
            player_speed = 260.0
            attack_damage = 29
            attack_range = 235.0
            max_hp = 120.0
    hp = max_hp
    player_pos = Vector2.ZERO
    level = 1
    xp = 0
    xp_to_next = 40
    gold = 0
    potions = 0
    inventory.clear()
    enemies.clear()
    drops.clear()
    equipped_weapon = "Нет"
    equipped_armor = "Нет"
    game_over = false
    inventory_open = false
    spawn_timer = 0.0
    auto_attack_timer = 0.0
    message = "Лесные земли: найди врагов и собирай добычу"
    _spawn_enemy(Vector2(100, -190))
    _spawn_enemy(Vector2(-210, 80))
    _spawn_enemy(Vector2(220, 170))
    mode = "game"

func _auto_attack() -> void:
    if attack_cooldown > 0.0 or enemies.is_empty():
        return
    var best_distance := attack_range
    var found := false
    for enemy in enemies:
        var d := player_pos.distance_to(enemy["pos"])
        if d < best_distance:
            best_distance = d
            found = true
    if found:
        _attack()

func _attack() -> void:
    if attack_cooldown > 0.0:
        return
    attack_cooldown = 0.52
    var best_index := -1
    var best_distance := attack_range
    for i in range(enemies.size()):
        var d := player_pos.distance_to(enemies[i]["pos"])
        if d < best_distance:
            best_distance = d
            best_index = i
    if best_index < 0:
        message = "Враг слишком далеко"
        return
    var enemy: Dictionary = enemies[best_index]
    enemy["hp"] = int(enemy["hp"]) - attack_damage
    enemy["flash"] = 0.2
    if int(enemy["hp"]) <= 0:
        var loot_roll := randf()
        var loot_kind := "gold"
        if loot_roll < 0.22:
            loot_kind = "potion"
        elif loot_roll < 0.42:
            loot_kind = "weapon"
        elif loot_roll < 0.58:
            loot_kind = "armor"
        drops.append({"pos": enemy["pos"], "kind": loot_kind, "bob": randf() * TAU})
        enemies.remove_at(best_index)
        message = "Враг повержен! Подойди к добыче."
        xp += 12
        if xp >= xp_to_next:
            xp -= xp_to_next
            level += 1
            xp_to_next = int(float(xp_to_next) * 1.4)
            max_hp += 10.0
            hp = max_hp
            message = "Новый уровень: %d!" % level
    else:
        enemies[best_index] = enemy
        message = "Попадание!"

func _spawn_enemy(pos: Vector2) -> void:
    var kind := randi() % 3
    var enemy_hp := 58
    var enemy_speed := 68.0
    var enemy_damage := 7.0
    if kind == 1:
        enemy_hp = 95
        enemy_speed = 48.0
        enemy_damage = 11.0
    elif kind == 2:
        enemy_hp = 42
        enemy_speed = 112.0
        enemy_damage = 5.0
    enemies.append({"pos": pos, "hp": enemy_hp, "max_hp": enemy_hp, "speed": enemy_speed, "damage": enemy_damage, "attack_timer": 0.6, "flash": 0.0, "kind": kind})

func _pickup_drop(drop: Dictionary) -> void:
    var kind := str(drop["kind"])
    if kind == "gold":
        gold += 8
        message = "Подобрано золото: +8"
    else:
        if inventory.size() >= INVENTORY_SIZE:
            message = "Инвентарь заполнен!"
            return
        inventory.append({"kind": kind, "name": _item_name(kind)})
        if kind == "potion":
            potions += 1
        message = "В инвентаре: " + _item_name(kind)

func _item_name(kind: String) -> String:
    match kind:
        "potion": return "Зелье"
        "weapon": return "Клинок"
        "armor": return "Доспех"
    return "Предмет"

func _use_inventory_item(slot: int) -> void:
    if slot < 0 or slot >= inventory.size():
        return
    var item: Dictionary = inventory[slot]
    var kind := str(item["kind"])
    if kind == "potion":
        if hp >= max_hp:
            message = "Здоровье уже полное"
            return
        hp = minf(max_hp, hp + 45.0)
        potions = maxi(0, potions - 1)
        inventory.remove_at(slot)
        message = "Зелье использовано"
    elif kind == "weapon":
        equipped_weapon = str(item["name"])
        attack_damage += 8
        inventory.remove_at(slot)
        message = "Клинок экипирован: урон увеличен"
    elif kind == "armor":
        equipped_armor = str(item["name"])
        max_hp += 20.0
        hp = minf(max_hp, hp + 20.0)
        inventory.remove_at(slot)
        message = "Доспех экипирован: здоровье увеличено"
    queue_redraw()

func _restart() -> void:
    _start_game(selected_class)

func _draw() -> void:
    if mode == "select":
        _draw_character_select()
        return
    draw_set_transform(Vector2(360, 650) - player_pos)
    _draw_forest()
    for drop in drops:
        _draw_drop(drop)
    for enemy in enemies:
        _draw_enemy(enemy)
    _draw_player()
    draw_set_transform(Vector2.ZERO)
    _draw_hud()
    _draw_controls()
    if inventory_open:
        _draw_inventory()
    if game_over:
        draw_rect(Rect2(0, 0, 720, 1280), Color(0, 0, 0, 0.76))
        _draw_text("ПУТЕШЕСТВИЕ ОКОНЧЕНО", Vector2(360, 590), 34, Color(1.0, 0.55, 0.35), HORIZONTAL_ALIGNMENT_CENTER)
        draw_rect(Rect2(205, 680, 310, 100), Color(0.24, 0.19, 0.12))
        _draw_text("ЗАНОВО", Vector2(360, 742), 22, Color.WHITE, HORIZONTAL_ALIGNMENT_CENTER)

func _draw_character_select() -> void:
    # Keep the first screen deliberately simple and reliable on mobile GPUs.
    draw_rect(Rect2(0, 0, 720, 1280), Color(0.035, 0.075, 0.055, 1.0))
    draw_rect(Rect2(0, 0, 720, 300), Color(0.07, 0.14, 0.09, 1.0))
    draw_circle(Vector2(360, 330), 115, Color(0.12, 0.25, 0.13, 1.0))
    draw_circle(Vector2(360, 330), 82, Color(0.16, 0.31, 0.16, 1.0))
    _draw_text("DIABLO MOBILE", Vector2(360, 145), 42, Color(0.95, 0.78, 0.42), HORIZONTAL_ALIGNMENT_CENTER)
    _draw_text("ВЫБЕРИ ГЕРОЯ", Vector2(360, 440), 30, Color(0.9, 0.91, 0.78), HORIZONTAL_ALIGNMENT_CENTER)
    _draw_class_card(Rect2(25, 510, 210, 470), "ВОИН", "Много здоровья\\nБлижний бой", "warrior")
    _draw_class_card(Rect2(255, 510, 210, 470), "МАГ", "Магические атаки\\nБольшая дальность", "mage")
    _draw_class_card(Rect2(485, 510, 210, 470), "ЛУЧНИК", "Быстрый герой\\nДальний бой", "archer")
    _draw_text("Нажми на карточку героя", Vector2(360, 1080), 22, Color(0.95, 0.86, 0.63), HORIZONTAL_ALIGNMENT_CENTER)

r2(360, 1080), 20, Color(0.9, 0.85, 0.68), HORIZONTAL_ALIGNMENT_CENTER)

func _draw_class_card(rect: Rect2, heading: String, description: String, hero_class: String) -> void:
    draw_rect(rect, Color(0.07, 0.12, 0.09, 0.94))
    draw_rect(rect, Color(0.55, 0.46, 0.28), false, 4)
    var center := Vector2(rect.position.x + rect.size.x * 0.5, rect.position.y + 165)
    _draw_hero_art(center, hero_class, 1.65)
    _draw_text(heading, Vector2(center.x, rect.position.y + 310), 25, Color(0.95, 0.78, 0.43), HORIZONTAL_ALIGNMENT_CENTER)
    var lines := description.split("\n")
    for j in range(lines.size()):
        _draw_text(lines[j], Vector2(center.x, rect.position.y + 360 + j * 34), 16, Color(0.82, 0.87, 0.8), HORIZONTAL_ALIGNMENT_CENTER)
    draw_rect(Rect2(rect.position.x + 25, rect.position.y + 435, 160, 42), Color(0.26, 0.32, 0.19))
    _draw_text("ВЫБРАТЬ", Vector2(center.x, rect.position.y + 464), 18, Color.WHITE, HORIZONTAL_ALIGNMENT_CENTER)

func _draw_forest() -> void:
    draw_rect(Rect2(player_pos - Vector2(2600, 2600), Vector2(5200, 5200)), Color(0.12, 0.22, 0.12))
    var base_x := int(floor(player_pos.x / 190.0))
    var base_y := int(floor(player_pos.y / 190.0))
    for gy in range(base_y - 6, base_y + 7):
        for gx in range(base_x - 5, base_x + 6):
            var cell := Vector2(float(gx) * 190.0, float(gy) * 190.0)
            var hash_value := abs(gx * 928371 + gy * 689287)
            var ground_color := Color(0.13, 0.24, 0.13) if hash_value % 3 == 0 else Color(0.15, 0.26, 0.14)
            draw_rect(Rect2(cell, Vector2(190, 190)), ground_color)
            for k in range(5):
                var px := float((hash_value + k * 71) % 170) + 10.0
                var py := float((hash_value / 7 + k * 43) % 170) + 10.0
                draw_circle(cell + Vector2(px, py), 2.2, Color(0.25, 0.34, 0.17, 0.7))
            if hash_value % 4 == 0:
                _draw_tree(cell + Vector2(40.0 + float(hash_value % 100), 45.0 + float((hash_value / 3) % 100)), 0.85 + float(hash_value % 35) / 100.0)
    # A winding mossy path, fixed in world coordinates.
    for i in range(-10, 11):
        var path_pos := Vector2(float(i) * 145.0, sin(float(i) * 0.35) * 95.0)
        draw_circle(path_pos, 42, Color(0.30, 0.28, 0.17, 0.35))
        draw_circle(path_pos, 30, Color(0.34, 0.31, 0.19, 0.3))

func _draw_tree(pos: Vector2, scale_value: float) -> void:
    _draw_ellipse(pos + Vector2(0, 18 * scale_value), Vector2(28, 10) * scale_value, Color(0.02, 0.06, 0.025, 0.45))
    draw_rect(Rect2(pos + Vector2(-7, -5) * scale_value, Vector2(14, 58) * scale_value), Color(0.24, 0.15, 0.08))
    draw_circle(pos + Vector2(-13, -31) * scale_value, 35 * scale_value, Color(0.07, 0.22, 0.09))
    draw_circle(pos + Vector2(15, -40) * scale_value, 39 * scale_value, Color(0.09, 0.29, 0.11))
    draw_circle(pos + Vector2(0, -62) * scale_value, 31 * scale_value, Color(0.13, 0.35, 0.14))
    draw_circle(pos + Vector2(-10, -70) * scale_value, 12 * scale_value, Color(0.19, 0.42, 0.17, 0.8))

func _draw_player() -> void:
    _draw_hero_art(player_pos, selected_class, 1.0)
    if hit_flash > 0.0:
        draw_circle(player_pos + Vector2(0, -18), 35, Color(1.0, 0.25, 0.18, hit_flash * 1.5))

func _draw_hero_art(p: Vector2, hero_class: String, scale_value: float) -> void:
    _draw_ellipse(p + Vector2(0, 25) * scale_value, Vector2(27, 11) * scale_value, Color(0, 0, 0, 0.38))
    var robe_color := Color(0.25, 0.34, 0.48)
    if hero_class == "mage":
        robe_color = Color(0.35, 0.20, 0.58)
    elif hero_class == "archer":
        robe_color = Color(0.20, 0.40, 0.23)
    var body := PackedVector2Array([
        p + Vector2(0, -12) * scale_value, p + Vector2(22, 10) * scale_value,
        p + Vector2(17, 43) * scale_value, p + Vector2(-17, 43) * scale_value,
        p + Vector2(-22, 10) * scale_value
    ])
    draw_colored_polygon(body, robe_color)
    draw_circle(p + Vector2(0, -24) * scale_value, 16 * scale_value, Color(0.78, 0.62, 0.46))
    draw_circle(p + Vector2(-6, -26) * scale_value, 2.4 * scale_value, Color(0.08, 0.06, 0.05))
    draw_circle(p + Vector2(6, -26) * scale_value, 2.4 * scale_value, Color(0.08, 0.06, 0.05))
    if hero_class == "warrior":
        draw_arc(p + Vector2(0, -26) * scale_value, 19 * scale_value, PI, TAU, 24, Color(0.65, 0.68, 0.7), 5 * scale_value)
        draw_rect(Rect2(p + Vector2(17, -5) * scale_value, Vector2(7, 42) * scale_value), Color(0.65, 0.68, 0.72))
        draw_rect(Rect2(p + Vector2(12, 7) * scale_value, Vector2(17, 5) * scale_value), Color(0.8, 0.66, 0.32))
    elif hero_class == "mage":
        draw_colored_polygon(PackedVector2Array([p + Vector2(-17, -30) * scale_value, p + Vector2(0, -66) * scale_value, p + Vector2(17, -30) * scale_value]), Color(0.16, 0.12, 0.3))
        draw_line(p + Vector2(22, -5) * scale_value, p + Vector2(30, 42) * scale_value, Color(0.48, 0.29, 0.14), 5 * scale_value)
        draw_circle(p + Vector2(22, -8) * scale_value, 9 * scale_value, Color(0.35, 0.75, 1.0))
    else:
        draw_arc(p + Vector2(0, -25) * scale_value, 20 * scale_value, PI, TAU, 24, Color(0.18, 0.14, 0.08), 7 * scale_value)
        draw_arc(p + Vector2(25, 4) * scale_value, 25 * scale_value, -1.2, 1.2, 18, Color(0.65, 0.43, 0.19), 4 * scale_value)
        draw_line(p + Vector2(24, -20) * scale_value, p + Vector2(24, 30) * scale_value, Color(0.75, 0.64, 0.4), 2 * scale_value)

func _draw_enemy(enemy: Dictionary) -> void:
    var p: Vector2 = enemy["pos"]
    var kind := int(enemy["kind"])
    var body_color := Color(0.47, 0.19, 0.14)
    if kind == 1:
        body_color = Color(0.34, 0.27, 0.43)
    elif kind == 2:
        body_color = Color(0.28, 0.46, 0.20)
    if float(enemy["flash"]) > 0.0:
        body_color = Color(1.0, 0.85, 0.42)
    _draw_ellipse(p + Vector2(0, 18), Vector2(26, 10), Color(0, 0, 0, 0.4))
    if kind == 0:
        draw_circle(p + Vector2(0, -8), 23, body_color)
        draw_colored_polygon(PackedVector2Array([p + Vector2(-16, -22), p + Vector2(-28, -46), p + Vector2(-5, -27)]), body_color.darkened(0.4))
        draw_colored_polygon(PackedVector2Array([p + Vector2(16, -22), p + Vector2(28, -46), p + Vector2(5, -27)]), body_color.darkened(0.4))
    elif kind == 1:
        draw_circle(p + Vector2(0, -8), 30, body_color)
        draw_circle(p + Vector2(-22, 2), 13, body_color.lightened(0.1))
        draw_circle(p + Vector2(22, 2), 13, body_color.lightened(0.1))
        draw_colored_polygon(PackedVector2Array([p + Vector2(-18, -27), p + Vector2(-28, -47), p + Vector2(-4, -30)]), Color(0.2, 0.16, 0.22))
        draw_colored_polygon(PackedVector2Array([p + Vector2(18, -27), p + Vector2(28, -47), p + Vector2(4, -30)]), Color(0.2, 0.16, 0.22))
    else:
        draw_circle(p + Vector2(0, -10), 20, body_color)
        draw_colored_polygon(PackedVector2Array([p + Vector2(-13, -24), p + Vector2(-25, -51), p + Vector2(-3, -30)]), Color(0.12, 0.28, 0.1))
        draw_colored_polygon(PackedVector2Array([p + Vector2(13, -24), p + Vector2(25, -51), p + Vector2(3, -30)]), Color(0.12, 0.28, 0.1))
        draw_circle(p + Vector2(-8, -10), 3, Color(0.9, 1.0, 0.35))
        draw_circle(p + Vector2(8, -10), 3, Color(0.9, 1.0, 0.35))
    draw_circle(p + Vector2(-7, -10), 3, Color(1.0, 0.72, 0.2))
    draw_circle(p + Vector2(7, -10), 3, Color(1.0, 0.72, 0.2))
    draw_rect(Rect2(p + Vector2(-24, -54), Vector2(48, 6)), Color(0.08, 0.06, 0.05))
    draw_rect(Rect2(p + Vector2(-24, -54), Vector2(48.0 * float(enemy["hp"]) / float(enemy["max_hp"]), 6)), Color(0.82, 0.12, 0.1))

func _draw_drop(drop: Dictionary) -> void:
    var p: Vector2 = drop["pos"]
    var kind := str(drop["kind"])
    var tint := Color(1.0, 0.76, 0.2)
    if kind == "potion":
        tint = Color(0.9, 0.18, 0.22)
    elif kind == "weapon":
        tint = Color(0.75, 0.82, 0.92)
    elif kind == "armor":
        tint = Color(0.25, 0.72, 0.95)
    draw_circle(p, 18, Color(tint.r, tint.g, tint.b, 0.18))
    if kind == "weapon":
        draw_line(p + Vector2(-9, 9), p + Vector2(9, -9), tint, 6)
        draw_line(p + Vector2(-12, 5), p + Vector2(-4, 13), Color(0.55, 0.3, 0.12), 4)
    else:
        draw_circle(p, 10, tint)
        draw_circle(p + Vector2(-3, -3), 3, Color.WHITE)

func _draw_hud() -> void:
    draw_rect(Rect2(18, 18, 684, 150), Color(0.025, 0.045, 0.035, 0.88))
    _draw_text("%s  •  УРОВЕНЬ %d" % [class_name_text, level], Vector2(38, 57), 26, Color(0.94, 0.81, 0.53))
    draw_rect(Rect2(38, 76, 300, 17), Color(0.18, 0.06, 0.06))
    draw_rect(Rect2(38, 76, 300.0 * hp / max_hp, 17), Color(0.78, 0.12, 0.12))
    _draw_text("%d/%d HP" % [int(hp), int(max_hp)], Vector2(350, 91), 17, Color.WHITE)
    draw_rect(Rect2(38, 106, 300, 9), Color(0.06, 0.12, 0.18))
    draw_rect(Rect2(38, 106, 300.0 * float(xp) / float(xp_to_next), 9), Color(0.2, 0.62, 0.92))
    _draw_text("Золото: %d   Зелья: %d" % [gold, potions], Vector2(38, 145), 17, Color(0.94, 0.82, 0.52))
    draw_rect(Rect2(580, 28, 112, 108), Color(0.22, 0.25, 0.16))
    draw_rect(Rect2(580, 28, 112, 108), Color(0.75, 0.68, 0.42), false, 3)
    _draw_text("СУМКА", Vector2(636, 91), 20, Color.WHITE, HORIZONTAL_ALIGNMENT_CENTER)
    _draw_text(message, Vector2(360, 198), 16, Color(0.94, 0.9, 0.75), HORIZONTAL_ALIGNMENT_CENTER)

func _draw_controls() -> void:
    draw_circle(joystick_center, 82, Color(0.05, 0.07, 0.06, 0.62))
    draw_arc(joystick_center, 82, 0, TAU, 48, Color(0.7, 0.72, 0.62, 0.7), 3)
    draw_circle(joystick_knob, 36, Color(0.42, 0.49, 0.37, 0.9))
    draw_arc(joystick_knob, 36, 0, TAU, 36, Color(0.85, 0.88, 0.76), 2)
    draw_circle(Vector2(570, 1085), 78, Color(0.4, 0.12, 0.08, 0.82))
    draw_arc(Vector2(570, 1085), 78, 0, TAU, 48, Color(0.95, 0.64, 0.35), 4)
    _draw_text("АТАКА", Vector2(570, 1095), 23, Color.WHITE, HORIZONTAL_ALIGNMENT_CENTER)

func _draw_inventory() -> void:
    draw_rect(Rect2(0, 0, 720, 1280), Color(0, 0, 0, 0.72))
    draw_rect(Rect2(28, 230, 664, 790), Color(0.07, 0.09, 0.07, 0.98))
    draw_rect(Rect2(28, 230, 664, 790), Color(0.67, 0.55, 0.31), false, 4)
    _draw_text("ИНВЕНТАРЬ", Vector2(360, 285), 31, Color(0.94, 0.8, 0.5), HORIZONTAL_ALIGNMENT_CENTER)
    _draw_text("Оружие: %s    Броня: %s" % [equipped_weapon, equipped_armor], Vector2(55, 320), 16, Color.WHITE)
    for slot in range(INVENTORY_SIZE):
        var col := slot % 5
        var row := int(slot / 5)
        var rect := Rect2(48 + col * 126, 350 + row * 126, 108, 108)
        draw_rect(rect, Color(0.13, 0.16, 0.12))
        draw_rect(rect, Color(0.48, 0.43, 0.3), false, 2)
        if slot < inventory.size():
            var item: Dictionary = inventory[slot]
            var kind := str(item["kind"])
            var tint := Color(0.95, 0.75, 0.2)
            if kind == "potion":
                tint = Color(0.9, 0.2, 0.25)
            elif kind == "weapon":
                tint = Color(0.75, 0.82, 0.9)
            elif kind == "armor":
                tint = Color(0.2, 0.65, 0.9)
            draw_circle(rect.position + Vector2(54, 42), 18, tint)
            _draw_text(str(item["name"]), rect.position + Vector2(54, 87), 15, Color.WHITE, HORIZONTAL_ALIGNMENT_CENTER)
    _draw_text("Нажми на предмет: зелье — использовать, экипировка — надеть", Vector2(360, 910), 16, Color(0.85, 0.84, 0.75), HORIZONTAL_ALIGNMENT_CENTER)
    _draw_text("Коснись вне сумки, чтобы закрыть", Vector2(360, 960), 16, Color(0.7, 0.75, 0.68), HORIZONTAL_ALIGNMENT_CENTER)

func _draw_text(value: String, pos: Vector2, size: int, color: Color, align: HorizontalAlignment = HORIZONTAL_ALIGNMENT_LEFT) -> void:
    draw_string(ui_font, pos, value, align, -1, size, color)

func _draw_ellipse(center: Vector2, radius: Vector2, color: Color) -> void:
    var points := PackedVector2Array()
    for i in range(24):
        var angle := TAU * float(i) / 24.0
        points.append(center + Vector2(cos(angle) * radius.x, sin(angle) * radius.y))
    draw_colored_polygon(points, color)
