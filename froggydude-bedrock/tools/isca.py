"""A isca de carne (FroggyBaitGoal do Java): o pedaço atravessado na boca, encolhendo a cada mordida, e o guia que leva ele até ela.

O desenho da carne é o do próprio jogo ("textures/items/beef_raw"): nada do Minecraft vai dentro do pacote.
"""
# o item e o desenho dele no pacote do jogo, na ordem do número que vai na propriedade froggydude:carne (0 = nada na boca)
CARNES = (('beef', 'beef_raw'), ('cooked_beef', 'beef_cooked'), ('porkchop', 'porkchop_raw'), ('cooked_porkchop', 'porkchop_cooked'),
          ('chicken', 'chicken_raw'), ('cooked_chicken', 'chicken_cooked'), ('mutton', 'mutton_raw'), ('cooked_mutton', 'mutton_cooked'),
          ('rabbit', 'rabbit_raw'), ('cooked_rabbit', 'rabbit_cooked'), ('rotten_flesh', 'rotten_flesh'))
# FroggydudeRenderer: o item no chão (metade do tamanho, 2 px mais alto) x 1,4, girado 45 graus, no meio da boca
LADO, SOBE, BOCA = 16 * 0.5 * 1.4, 2 * 1.4, (0, 26 - 2.5, -4.5 - 1)
METADE, DE, ATE = 7.0, 2, 21         # STOLEN_HALF, SWALLOW_FROM, FroggyStealGoal.SWALLOW (ticks)


def geo(corpo):
    ossos = [{k: v for k, v in b.items() if k != 'cubes'} for b in corpo['bones'] if b['name'] in ('root', 'waist', 'body', 'head')]
    x, y, z = BOCA
    ossos.append({'name': 'carne', 'parent': 'head', 'pivot': [x, y, z]})
    # o osso de fora encolhe pro meio da boca; o de dentro é o ícone girado (encolhe torto, como lá)
    ossos.append({'name': 'carne_item', 'parent': 'carne', 'pivot': [x, y, z], 'rotation': [0, 0, -45], 'cubes': [{
        'origin': [x - LADO / 2, round(y + SOBE - LADO / 2, 4), z - 0.35], 'size': [LADO, LADO, 0.7],
        'uv': {'south': {'uv': [0, 0], 'uv_size': [16, 16]}, 'north': {'uv': [16, 0], 'uv_size': [-16, 16]}}}]})
    return {'description': {'identifier': 'geometry.froggydude.carne', 'texture_width': 16, 'texture_height': 16,
                            'visible_bounds_width': 8, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 1, 0]}, 'bones': ossos}


def encolhe():
    """Os quadros da carne dentro da própria mordida (weapon_eat): a ponta de dentro fica na boca e a de fora vai encurtando."""
    def em(t):
        k = min(1, max(0, (t - DE) / (ATE - DE)))
        fora = 1 - 0.92 * k
        return [round(-METADE * (0.15 - fora), 4), 0, 0], [round(fora, 4), round(1 - 0.2 * k, 4), 1]
    q = {f'{t / 20:g}': em(t) for t in (DE, ATE)}
    return {'position': {t: p for t, (p, _) in q.items()}, 'scale': {t: s for t, (_, s) in q.items()}}


def guia():
    """
    O alvo de mentira em cima da carne: o andar do jogo só sabe ir atrás de bicho, então ele "persegue" este aqui e dá a volta em parede e
    buraco sozinho. Ninguém vê, não encosta em nada e some quando ele chega.
    """
    return ({'format_version': '1.21.100', 'minecraft:entity': {
        'description': {'identifier': 'froggydude:isca', 'is_spawnable': False, 'is_summonable': True},
        'components': {
            'minecraft:type_family': {'family': ['inanimate', 'froggydude_isca']}, 'minecraft:health': {'value': 1, 'max': 1},
            'minecraft:collision_box': {'width': 0.05, 'height': 0.05}, 'minecraft:physics': {'has_gravity': False, 'has_collision': False},
            'minecraft:pushable': {'is_pushable': False, 'is_pushable_by_piston': False},
            'minecraft:damage_sensor': {'triggers': [{'cause': 'all', 'deals_damage': 'no'}]},
            'minecraft:breathable': {'breathes_water': True, 'breathes_air': True, 'breathes_solids': True}}}},
            {'format_version': '1.10.0', 'minecraft:client_entity': {'description': {
                'identifier': 'froggydude:isca', 'materials': {'default': 'entity_alphatest'}, 'textures': {'default': 'textures/entity/froggydude/lingua'},
                'geometry': {'default': 'geometry.froggydude.nada'}, 'render_controllers': ['controller.render.default']}}})


NADA = {'description': {'identifier': 'geometry.froggydude.nada', 'texture_width': 16, 'texture_height': 16}, 'bones': [{'name': 'raiz', 'pivot': [0, 0, 0]}]}
