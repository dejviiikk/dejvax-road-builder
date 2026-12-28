"""Validate complete block asset chains and distributable jar contents, without dependencies."""
from pathlib import Path
import json
import struct
import zipfile

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
MOD = 'dejvax_road_builder'


def verify():
    files = list(RES.rglob('*.json'))
    for path in files:
        json.loads(path.read_text(encoding='utf-8'))
    blocks = list((RES / f'assets/{MOD}/blockstates').glob('*.json'))
    assert len(blocks) == 24
    languages = [json.loads((RES / f'assets/{MOD}/lang/{lang}.json').read_text(encoding='utf-8')) for lang in ['cs_cz', 'en_us']]
    auto_keys = [{key for key in entries if key.startswith('roadbuilder.auto.')} for entries in languages]
    assert auto_keys[0] == auto_keys[1] and len(auto_keys[0]) >= 50, 'Incomplete automatic UI translation'
    for entries in languages:
        assert f'item.{MOD}.automatic_road_builder' in entries
    definition = json.loads((RES / f'assets/{MOD}/items/automatic_road_builder.json').read_text())
    assert definition['model']['model'] == f'{MOD}:item/automatic_road_builder'
    assert (RES / f'assets/{MOD}/models/item/automatic_road_builder.json').is_file()
    for block in blocks:
        name = block.stem
        for related in [f'assets/{MOD}/models/block/{name}.json', f'assets/{MOD}/items/{name}.json',
                        f'data/{MOD}/loot_table/blocks/{name}.json', f'data/{MOD}/recipe/{name}.json']:
            assert (RES / related).is_file(), related
        state = json.loads(block.read_text())
        for variant in state['variants'].values():
            model_path = RES / ('assets/' + variant['model'].replace(':', '/models/') + '.json')
            assert model_path.is_file(), model_path
            model = json.loads(model_path.read_text())
            for texture in model['textures'].values():
                texture_path = RES / ('assets/' + texture.replace(':', '/textures/') + '.png')
                assert texture_path.is_file(), texture_path
        for language in ['cs_cz', 'en_us']:
            entries = json.loads((RES / f'assets/{MOD}/lang/{language}.json').read_text(encoding='utf-8'))
            assert f'block.{MOD}.{name}' in entries
    for path in RES.rglob('*.png'):
        data = path.read_bytes()
        assert data[:8] == b'\x89PNG\r\n\x1a\n', path
        assert struct.unpack('>II', data[16:24]) == (16, 16), path
    version = next(line.split('=', 1)[1] for line in (ROOT / 'gradle.properties').read_text().splitlines() if line.startswith('version='))
    jars = list((ROOT / 'build/libs').glob(f'dejvax-road-builder-{version}.jar'))
    assert len(jars) == 1, 'Expected exactly one distributable jar'
    with zipfile.ZipFile(jars[0]) as jar:
        names = jar.namelist()
        metadata = json.loads(jar.read('fabric.mod.json'))
        assert metadata['version'] == version
        assert metadata['depends']['minecraft'] == '26.3'
        assert 'cz/dejvax/roadbuilder/RoadBuilder.class' in names
        assert 'cz/dejvax/roadbuilder/client/RoadBuilderClient.class' in names
        assert 'cz/dejvax/roadbuilder/client/ClientUpdateChecker.class' in names
        assert 'cz/dejvax/roadbuilder/update/UpdateCatalog.class' in names
        assert 'cz/dejvax/roadbuilder/automatic/AutomaticService.class' in names
        assert 'cz/dejvax/roadbuilder/automatic/BuildHistory.class' in names
        assert 'cz/dejvax/roadbuilder/client/AutomaticScreen.class' in names
        assert metadata['entrypoints']['client'] == ['cz.dejvax.roadbuilder.client.RoadBuilderClient']
        assert not any('GameTest' in n or 'dejvax_road_builder_test' in n or 'cz/dejvax/roadbuilder/test/' in n or 'test.client.mixins' in n for n in names)
        assert not any(n.startswith(('saves/', 'run/', '.env', 'logs/')) for n in names)
        assert not any(n.startswith('fixtures/') for n in names)
        for path in RES.rglob('*'):
            if path.is_file(): assert path.relative_to(RES).as_posix() in names, path
    print(f'PASS: {len(blocks)} complete block asset chains, {len(files)} JSON files, textures and distributable JAR.')


if __name__ == '__main__':
    verify()
