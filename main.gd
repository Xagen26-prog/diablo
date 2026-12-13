extends Node2D

const VIEW_SIZE := Vector2(720.0, 1280.0)
const PLAYER_SPEED := 255.0
const ENEMY_SPEED := 82.0
const ATTACK_RANGE := 145.0
const MAX_ENEMIES := 7

var player_pos := Vector2(360, 650)
var move_vector := Vector2.ZERO
var hp := 100.0
var max_hp := 100.0
var level := 1
var xp := 0
var xp_to_next := 30
var attack_cooldown := 0.0
var auto_attack_timer := 0.0
const AUTO_ATTACK_INTERVAL := 0.55
var hit_flash := 0.0
var joystick_touch := -1
var joystick_center := Vector2(145, 1085)
var joystick_knob := Vector2(145, 1085)
var attack_touch := -1
var enemies: Array[Dictionary] = []
var drops: Array[Dictionary] = []
var spawn_timer := 0.0
var gold := 0
var potions := 0
var game_over := false
var message := "Найди монстров и коснись кнопки атаки"

var ui_font: Font

func _ready() -> void:
    ui_font = ThemeDB.fallback_font
    _spawn_enemy(Vector2(360, 330))
    _spawn_enemy(Vector2(520, 450))
    _spawn_enemy(Vector2(190, 440))
    set_process(true)

func _process(delta: float) -> void:
    if game_over:
        queue_redraw()
        return

    attack_cooldown = maxf(0.0, attack_cooldown - delta)
    auto_attack_timer -= delta
    if auto_attack_timer <= 0.0:
        _auto_attack()
        auto_attack_timer = AUTO_ATTACK_INTERVAL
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
        player_pos += move_vector.normalized() * PLAYER_SPEED * delta

    for i in range(enemies.size() - 1, -1, -1):
        var enemy: Dictionary = enemies[i]
        var pos: Vector2 = enemy["pos"]
        var to_player := player_pos - pos
        var distance := to_player.length()
        if distance > 36.0:
            var enemy_speed := float(enemy.get("speed", ENEMY_SPEED))
            pos += to_player.normalized() * enemy_speed * delta
            enemy["pos"] = pos
        enemy["attack_timer"] = maxf(0.0, float(enemy["attack_timer"]) - delta)
        enemy["flash"] = maxf(0.0, float(enemy.get("flash", 0.0)) - delta)
        if distance < 48.0 and float(enemy["attack_timer"]) <= 0.0:
            hp -= 7.0
            enemy["attack_timer"] = 1.0
            hit_flash = 0.18
            if hp <= 0.0:
                hp = 0.0
                game_over = true
                message = "Герой пал. Нажми «Заново»."
        enemies[i] = enemy

    for i in range(drops.size() - 1, -1, -1):
        var drop: Dictionary = drops[i]
        if player_pos.distance_to(drop["pos"]) < 42.0:
            xp += int(drop.get("xp", 0))
            match str(drop.get("kind", "xp")):
                "potion":
                    potions += 1
                    hp = minf(max_hp, hp + 25.0)
                    message = "Найдено зелье здоровья!"
                "gold":
                    gold += 5
                    message = "Подобрано золото: +5"
                "gem":
                    gold += 15
                    message = "Найден редкий самоцвет: +15 золота"
            drops.remove_at(i)
            if xp >= xp_to_next:
                xp -= xp_to_next
                level += 1
                xp_to_next = int(float(xp_to_next) * 1.45)
                max_hp += 12.0
                hp = max_hp
                message = "Уровень повышен! Теперь уровень %d" % level

    if spawn_timer <= 0.0 and enemies.size() < MAX_ENEMIES:
        var edge_x := randf_range(-310.0, 310.0)
        var edge_y: float = [-500.0, 500.0][randi() % 2]
        _spawn_enemy(player_pos + Vector2(edge_x, edge_y))
        spawn_timer = 3.2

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
        if event.keycode == KEY_SPACE:
            _attack()
        elif event.keycode == KEY_R and game_over:
            _restart()

func _touch_pressed(index: int, pos: Vector2) -> void:
    if game_over:
        if Rect2(205, 680, 310, 100).has_point(pos):
            _restart()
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

func _auto_attack() -> void:
    if attack_cooldown > 0.0 or enemies.is_empty():
        return
    var closest := ATTACK_RANGE
    var found := false
    for enemy in enemies:
        var distance := player_pos.distance_to(enemy["pos"])
        if distance < closest:
            closest = distance
            found = true
    if found:
        _attack()

func _attack() -> void:
    if attack_cooldown > 0.0:
        return
    attack_cooldown = 0.48
    var best_index := -1
    var best_distance := ATTACK_RANGE
    for i in range(enemies.size()):
        var distance: float = player_pos.distance_to(enemies[i]["pos"])
        if distance < best_distance:
            best_distance = distance
            best_index = i
    if best_index >= 0:
        var enemy: Dictionary = enemies[best_index]
        enemy["hp"] = int(enemy["hp"]) - 25
        enemy["flash"] = 0.15
        if int(enemy["hp"]) <= 0:
            var loot_roll := randf()
            var loot_kind := "gold" if loot_roll < 0.55 else ("potion" if loot_roll < 0.85 else "gem")
            drops.append({"pos": enemy["pos"], "xp": 10, "kind": loot_kind})
            enemies.remove_at(best_index)
            message = "Монстр побеждён! Подбери сферу опыта."
        else:
            enemies[best_index] = enemy
            message = "Попадание!"
    else:
        message = "Подойди ближе к монстру."

func _spawn_enemy(pos: Vector2) -> void:
    var kind := randi() % 3
    var enemy_name := "grunt"
    var enemy_hp := 55
    var enemy_speed := 76.0
    if kind == 1:
        enemy_name = "brute"
        enemy_hp = 105
        enemy_speed = 48.0
    elif kind == 2:
        enemy_name = "runner"
        enemy_hp = 38
        enemy_speed = 125.0
    enemies.append({"pos": pos, "hp": enemy_hp, "max_hp": enemy_hp, "attack_timer": 0.5, "flash": 0.0, "kind": enemy_name, "speed": enemy_speed})

func _restart() -> void:
    player_pos = Vector2(360, 650)
    gold = 0
    potions = 0
    auto_attack_timer = 0.0
    hp = max_hp
    xp = 0
    level = 1
    xp_to_next = 30
    enemies.clear()
    drops.clear()
    game_over = false
    message = "Снова в бой!"
    _spawn_enemy(Vector2(360, 330))
    _spawn_enemy(Vector2(520, 450))
    _spawn_enemy(Vector2(190, 440))

func _draw() -> void:
    draw_set_transform(Vector2(360, 650) - player_pos)
    _draw_world()
    for drop in drops:
        var p: Vector2 = drop["pos"]
        var loot_color := Color(0.95, 0.75, 0.18)
        if str(drop.get("kind", "")) == "potion":
            loot_color = Color(0.95, 0.18, 0.22)
        elif str(drop.get("kind", "")) == "gem":
            loot_color = Color(0.25, 0.85, 1.0)
        draw_circle(p, 13, Color(loot_color.r, loot_color.g, loot_color.b, 0.22))
        draw_circle(p, 7, loot_color)
        draw_circle(p, 3, Color.WHITE)
    for enemy in enemies:
        _draw_enemy(enemy)
    _draw_player()
    draw_set_transform(Vector2.ZERO)
    _draw_hud()
    _draw_controls()
    if game_over:
        draw_rect(Rect2(0, 0, 720, 1280), Color(0, 0, 0, 0.68))
        _draw_text("ПОРАЖЕНИЕ", Vector2(360, 570), 42, Color(1.0, 0.35, 0.28), HORIZONTAL_ALIGNMENT_CENTER)
        draw_rect(Rect2(205, 680, 310, 100), Color(0.35, 0.16, 0.1), true)
        _draw_text("ЗАНОВО", Vector2(360, 742), 34, Color.WHITE, HORIZONTAL_ALIGNMENT_CENTER)

func _draw_world() -> void:
    draw_rect(Rect2(Vector2.ZERO, VIEW_SIZE), Color(0.075, 0.085, 0.09))
    # Diamond floor tiles create a simple isometric arena.
    for y in range(-1, 12):
        for x in range(-1, 13):
            var center := player_pos + Vector2(360 + (x - y) * 48, (x + y) * 27 - 320)
            var points := PackedVector2Array([
                center + Vector2(48, 0), center + Vector2(0, 27),
                center + Vector2(-48, 0), center + Vector2(0, -27)
            ])
            var shade := 0.10 + float((x + y) % 3) * 0.012
            draw_colored_polygon(points, Color(shade, shade + 0.015, shade + 0.012))
    # Ruined pillars around the arena.
    for pillar in [Vector2(70, 300), Vector2(650, 310), Vector2(95, 900), Vector2(625, 940)]:
        draw_rect(Rect2(pillar + Vector2(-13, -38), Vector2(26, 48)), Color(0.20, 0.19, 0.18))
        _draw_ellipse(pillar + Vector2(0, 10), Vector2(24, 11), Color(0.11, 0.11, 0.10))

func _draw_player() -> void:
    _draw_ellipse(player_pos + Vector2(0, 18), Vector2(25, 12), Color(0, 0, 0, 0.35))
    draw_circle(player_pos + Vector2(0, -13), 17, Color(0.82, 0.68, 0.48))
    var body := PackedVector2Array([
        player_pos + Vector2(0, -8), player_pos + Vector2(20, 12),
        player_pos + Vector2(13, 36), player_pos + Vector2(-13, 36),
        player_pos + Vector2(-20, 12)
    ])
    draw_colored_polygon(body, Color(0.18, 0.32, 0.48) if hit_flash <= 0.0 else Color(1.0, 0.35, 0.25))
    draw_circle(player_pos + Vector2(-6, -15), 3, Color(0.08, 0.08, 0.08))
    draw_circle(player_pos + Vector2(6, -15), 3, Color(0.08, 0.08, 0.08))
    draw_arc(player_pos + Vector2(0, 2), 28, -0.8, 0.8, 18, Color(0.45, 0.75, 1.0, 0.7), 3.0)

func _draw_enemy(enemy: Dictionary) -> void:
    var p: Vector2 = enemy["pos"]
    _draw_ellipse(p + Vector2(0, 14), Vector2(25, 11), Color(0, 0, 0, 0.4))
    var kind := str(enemy.get("kind", "grunt"))
    var tint := Color(0.75, 0.20, 0.18)
    var body_radius := 22.0
    if kind == "brute":
        tint = Color(0.42, 0.30, 0.58)
        body_radius = 29.0
    elif kind == "runner":
        tint = Color(0.20, 0.58, 0.34)
        body_radius = 17.0
    if float(enemy.get("flash", 0.0)) > 0.0:
        tint = Color(1.0, 0.85, 0.35)
    draw_circle(p + Vector2(0, -5), body_radius, tint)
    if kind == "brute":
        draw_rect(Rect2(p + Vector2(-23, -34), Vector2(46, 9)), Color(0.22, 0.16, 0.30))
        draw_circle(p + Vector2(-10, -9), 4, Color(1.0, 0.3, 0.2))
        draw_circle(p + Vector2(10, -9), 4, Color(1.0, 0.3, 0.2))
    elif kind == "runner":
        draw_colored_polygon(PackedVector2Array([p + Vector2(-12, -16), p + Vector2(-28, -29), p + Vector2(-5, -24)]), Color(0.12, 0.32, 0.20))
        draw_colored_polygon(PackedVector2Array([p + Vector2(12, -16), p + Vector2(28, -29), p + Vector2(5, -24)]), Color(0.12, 0.32, 0.20))
        draw_circle(p + Vector2(-6, -8), 3, Color(0.9, 1.0, 0.3))
        draw_circle(p + Vector2(6, -8), 3, Color(0.9, 1.0, 0.3))
    else:
        draw_colored_polygon(PackedVector2Array([p + Vector2(-16, -18), p + Vector2(-23, -35), p + Vector2(-4, -23)]), Color(0.35, 0.12, 0.12))
        draw_colored_polygon(PackedVector2Array([p + Vector2(16, -18), p + Vector2(23, -35), p + Vector2(4, -23)]), Color(0.35, 0.12, 0.12))
        draw_circle(p + Vector2(-7, -8), 3, Color(1.0, 0.75, 0.2))
        draw_circle(p + Vector2(7, -8), 3, Color(1.0, 0.75, 0.2))
    draw_circle(p + Vector2(-7, -8), 3, Color(1.0, 0.75, 0.2))
    draw_circle(p + Vector2(7, -8), 3, Color(1.0, 0.75, 0.2))
    draw_rect(Rect2(p + Vector2(-22, -42), Vector2(44, 5)), Color(0.12, 0.08, 0.08))
    draw_rect(Rect2(p + Vector2(-22, -42), Vector2(44.0 * float(enemy["hp"]) / float(enemy["max_hp"]), 5)), Color(0.8, 0.12, 0.1))

func _draw_hud() -> void:
    draw_rect(Rect2(22, 24, 676, 116), Color(0.035, 0.035, 0.045, 0.88))
    _draw_text("DIABLO MOBILE  •  УРОВЕНЬ %d" % level, Vector2(42, 65), 27, Color(0.92, 0.78, 0.52))
    _draw_text("ЗОЛОТО %d   ЗЕЛЬЯ %d   АВТОАТАКА: ВКЛ" % [gold, potions], Vector2(42, 155), 16, Color(0.95, 0.82, 0.48))
    draw_rect(Rect2(42, 83, 300, 18), Color(0.18, 0.07, 0.07))
    draw_rect(Rect2(42, 83, 300.0 * hp / max_hp, 18), Color(0.78, 0.12, 0.12))
    _draw_text("%d / %d HP" % [int(hp), int(max_hp)], Vector2(355, 100), 18, Color.WHITE)
    draw_rect(Rect2(42, 111, 300, 9), Color(0.08, 0.13, 0.18))
    draw_rect(Rect2(42, 111, 300.0 * float(xp) / float(xp_to_next), 9), Color(0.2, 0.62, 0.9))
    _draw_text("ОПЫТ %d / %d" % [xp, xp_to_next], Vector2(365, 125), 16, Color(0.65, 0.82, 1.0))
    _draw_text(message, Vector2(360, 175), 17, Color(0.9, 0.84, 0.68), HORIZONTAL_ALIGNMENT_CENTER)

func _draw_controls() -> void:
    draw_circle(joystick_center, 82, Color(0.08, 0.08, 0.10, 0.58))
    draw_arc(joystick_center, 82, 0, TAU, 48, Color(0.65, 0.65, 0.68, 0.65), 3)
    draw_circle(joystick_knob, 36, Color(0.45, 0.48, 0.52, 0.85))
    draw_arc(joystick_knob, 36, 0, TAU, 36, Color(0.85, 0.85, 0.88), 2)
    draw_circle(Vector2(570, 1085), 78, Color(0.42, 0.09, 0.08, 0.78))
    draw_arc(Vector2(570, 1085), 78, 0, TAU, 48, Color(0.95, 0.55, 0.35), 4)
    _draw_text("АТАКА", Vector2(570, 1095), 23, Color.WHITE, HORIZONTAL_ALIGNMENT_CENTER)
    _draw_text("WASD / стрелки и ПРОБЕЛ — тест на ПК", Vector2(360, 1225), 15, Color(0.65, 0.65, 0.68), HORIZONTAL_ALIGNMENT_CENTER)

func _draw_text(value: String, pos: Vector2, size: int, color: Color, align: HorizontalAlignment = HORIZONTAL_ALIGNMENT_LEFT) -> void:
    draw_string(ui_font, pos, value, align, -1, size, color)

func _draw_ellipse(center: Vector2, radius: Vector2, color: Color) -> void:
    var points := PackedVector2Array()
    for i in range(32):
        var angle := TAU * float(i) / 32.0
        points.append(center + Vector2(cos(angle) * radius.x, sin(angle) * radius.y))
    draw_colored_polygon(points, color)
