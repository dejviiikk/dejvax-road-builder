"""Maintain the Automatic Road Builder's bilingual UI and item assets."""
from pathlib import Path
import json

root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/dejvax_road_builder'
en = {
 'title':'Automatic Road Builder', 'ready':'Choose an area and propose roads. No points required.',
 'scan':'Propose roads', 'history':'Build history', 'build':'Build automatically', 'manual':'Build manually',
 'regenerate':'Generate another proposal', 'cancel':'Cancel / roll back', 'load':'Load more chunks…',
 'close':'Close', 'back':'Back', 'confirm':'Confirm', 'previous':'<', 'next':'>',
 'legend':'Grey: unknown · green: free · blue: water · red: obstacles · gold: proposal',
 'summary':'%s / %s scanned · %s blocks · %s existing road cells connected',
 'skipped':'Skipped: %s unknown · %s water · %s obstacles / steep',
 'load_warning':'Load/generate the selected area (up to 1089 chunks)? This can take time and use memory.',
 'build_warning':'Place the previewed network? Changes are recorded for Undo. Existing buildings are protected.',
 'permission':'Automatic roads require Creative mode and operator level 2 (or the singleplayer owner).',
 'storage':'History could not be saved/read. Automatic world changes are stopped; original files are preserved.',
 'history_full':'History reached its limit (64 builds / 500,000 entries). No world changes were started.',
 'invalid':'This action is unavailable. Refresh the proposal or choose a valid history entry.',
 'dimension':'Return to the dimension where this build was created.', 'busy':'A task is already running. Cancel it or wait for completion.',
 'scanning':'Scanning loaded terrain in small steps… Unknown chunks are skipped.',
 'planning':'Designing a connected street network locally…', 'preparing':'Validating the proposal against the world…',
 'preview':'Review the gold network and world preview. Unknown chunks, water, obstacles and steep terrain are skipped.',
 'no_route':'No safe connected corridor found. Water, structures, unknown chunks or slopes block this area.',
 'changed':'The terrain changed or a chunk unloaded. Generate a new proposal.',
 'building':'Building in server batches… Cancel starts a safe rollback.',
 'manual_hint':'Follow the world preview and place blocks manually. Reopen this tool to cancel the preview.',
 'rollback':'Restoring original blocks in batches…', 'cancelled':'Proposal cancelled. The world was not changed.',
 'loading':'Loading approved chunks asynchronously…', 'loaded':'Approved chunks are ready.',
 'unloaded':'Waiting for unloaded chunks. Move closer or explicitly confirm loading from this tool.',
 'failed':'The proposal failed safely. Check the server log and try a smaller area.',
 'built':'The road network is built. Undo is available in Build history.',
 'undone':'Original blocks restored. Redo is available in Build history.',
 'conflict':'Rollback preserved blocks changed by someone else. History records the conflict; Undo can be retried.',
 'undoing':'Restoring the original terrain…', 'undo':'Undo', 'redo':'Redo',
 'status.BUILT':'Built', 'status.UNDONE':'Undone', 'status.CONFLICT':'Conflict',
 'status.BUILDING':'Building', 'status.REDOING':'Redoing', 'status.UNDOING':'Undoing', 'status.ROLLBACK':'Rollback',
}
cs = {
 'title':'Automatic Road Builder', 'ready':'Vyber velikost a navrhni silnice. Bez označování bodů.',
 'scan':'Navrhnout silnice', 'history':'Historie staveb', 'build':'Postavit automaticky', 'manual':'Stavět ručně podle náhledu',
 'regenerate':'Vygenerovat jiný návrh', 'cancel':'Zrušit / vrátit stavbu', 'load':'Načíst další chunky…',
 'close':'Zavřít', 'back':'Zpět', 'confirm':'Potvrdit', 'previous':'<', 'next':'>',
 'legend':'Šedá: neznámé · zelená: volno · modrá: voda · červená: překážky · zlatá: návrh',
 'summary':'Sken %s / %s · %s bloků · napojeno %s bloků stávajících silnic',
 'skipped':'Vynecháno: %s neznámé · %s voda · %s překážky / svahy',
 'load_warning':'Načíst/vygenerovat oblast (až 1089 chunků)? Vyžaduje to čas a paměť.',
 'build_warning':'Postavit zobrazenou síť? Změny se uloží pro Undo. Existující budovy jsou chráněné.',
 'permission':'Automatická stavba vyžaduje Creative a oprávnění operátora 2 nebo vlastníka singleplayeru.',
 'storage':'Historii nelze uložit/načíst. Automatické změny jsou zastavené; původní soubory zůstávají.',
 'history_full':'Historie dosáhla limitu (64 staveb / 500 000 záznamů). Změny světa nezačaly.',
 'invalid':'Akce není dostupná. Obnov návrh nebo vyber platnou stavbu z historie.',
 'dimension':'Vrať se do dimenze, kde tato stavba vznikla.', 'busy':'Úloha již běží. Zruš ji nebo počkej na dokončení.',
 'scanning':'Postupně skenuji načtený terén… Neznámé chunky vynechávám.',
 'planning':'Lokálně navrhuji propojenou síť ulic…', 'preparing':'Ověřuji návrh proti aktuálnímu světu…',
 'preview':'Zkontroluj zlatou síť a náhled ve světě. Neznámé chunky, voda, překážky a svahy se vynechávají.',
 'no_route':'Nenalezen bezpečný propojený koridor. Oblast blokuje voda, stavby, neznámé chunky nebo svahy.',
 'changed':'Terén se změnil nebo se uvolnil chunk. Vygeneruj nový návrh.',
 'building':'Stavím v serverových dávkách… Zrušení spustí bezpečný rollback.',
 'manual_hint':'Pokládej bloky ručně podle náhledu. Zrušit náhled lze po otevření nástroje.',
 'rollback':'Po dávkách obnovuji původní bloky…', 'cancelled':'Návrh zrušen. Svět se nezměnil.',
 'loading':'Asynchronně načítám potvrzené chunky…', 'loaded':'Potvrzené chunky jsou připravené.',
 'unloaded':'Čekám na nenačtené chunky. Přesuň se blíž nebo potvrď jejich načtení v nástroji.',
 'failed':'Návrh bezpečně skončil chybou. Zkontroluj log serveru a zkus menší oblast.',
 'built':'Síť silnic je postavená. Undo najdeš v historii staveb.',
 'undone':'Původní bloky obnoveny. Redo najdeš v historii staveb.',
 'conflict':'Rollback zachoval cizí změny bloků. Historie hlásí konflikt; Undo můžeš opakovat.',
 'undoing':'Obnovuji původní terén…', 'undo':'Undo', 'redo':'Redo',
 'status.BUILT':'Postaveno', 'status.UNDONE':'Vráceno', 'status.CONFLICT':'Konflikt',
 'status.BUILDING':'Stavba', 'status.REDOING':'Redo', 'status.UNDOING':'Undo', 'status.ROLLBACK':'Rollback',
}
assert en.keys() == cs.keys()
for lang, translations in [('en_us',en),('cs_cz',cs)]:
    path=root/'lang'/f'{lang}.json'
    data=json.loads(path.read_text(encoding='utf-8'))
    data.update({'roadbuilder.auto.'+k:v for k,v in translations.items()})
    data['item.dejvax_road_builder.automatic_road_builder']='Automatic Road Builder Tool'
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
(root/'items/automatic_road_builder.json').write_text(json.dumps({'model':{'type':'minecraft:model','model':'dejvax_road_builder:item/automatic_road_builder'}},indent=2)+'\n')
(root/'models/item/automatic_road_builder.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'dejvax_road_builder:item/road_editor'}},indent=2)+'\n')
