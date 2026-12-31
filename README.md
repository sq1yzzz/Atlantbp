# AtlantQuestPro — структура
src/main/java/world/atlant/quest/
  AtlantQuestPro.java                                   (этап 4)
  db/Database.java  model/{PlayerData,Quest,Cosmetic}.java
  quest/QuestManager.java  bp/BattlePass.java           (этап 2)
  cosmetic/{Cosmetics,Economy}.java  util/Text.java     (этап 2)
  render/RenderEngine.java  listener/GameListener.java  (этап 3)
  gui/{Menu,BattlePassGui,QuestGui,ShopGui}.java
  cmd/Commands.java  hook/Papi.java                     (этап 4)
src/main/resources/{plugin,config,quests,battlepass,cosmetics}.yml

## Сборка и установка
Нужны JDK 21 и Maven: `mvn clean package` → `target/AtlantQuestPro-1.0.0.jar` в `plugins/`.
До запуска замените координаты в quests.yml и команды eco/points/crates/booster/lp на свои.

## Команды
/bp, /quests, /cosmetics (/shop), /aqp progress|xp|cosmetic give|reload
