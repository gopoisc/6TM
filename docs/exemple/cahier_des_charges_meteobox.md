# Cahier des charges — MétéoBox (exemple fictif)

*Document d'exemple écrit pour essayer la génération de 6TM. Le club et le système sont inventés.*

## 1. Contexte

Le club de voile du lac de Saint-Aubin organise des sorties chaque week-end. Aujourd'hui, les membres
doivent venir au ponton pour savoir s'il y a assez de vent. Le club souhaite une station météo
installée au bout du ponton, qui publie les conditions sur le site web du club.

## 2. Besoins

- Les membres doivent pouvoir connaître la vitesse et la direction du vent depuis chez eux.
- Les relevés doivent être publiés régulièrement, au moins toutes les 5 minutes.
- La station mesure aussi la température de l'air et l'humidité.
- Il n'y a pas de prise électrique sur le ponton : la station doit être autonome (panneau solaire).
- Un technicien bénévole installe la station et intervient en cas de panne.
- La station doit résister à la pluie et aux embruns.

## 3. Fonctionnement attendu

1. Toutes les 5 minutes, la station se réveille, alimente ses capteurs et fait ses mesures.
2. Elle filtre les mesures aberrantes, horodate le relevé et l'envoie au serveur web du club par radio.
3. Si le serveur n'accuse pas réception, elle réessaie.
4. Entre deux relevés, elle se met en veille pour économiser la batterie.
5. Si la batterie est vide, elle se met en défaut et attend l'intervention du technicien.

## 4. Contraintes

- Budget : 400 € de matériel.
- Portée radio : 2 km jusqu'au club-house.
- Mise en service avant le début de la saison (avril).

## 5. Phases de vie

Installation par le technicien, exploitation pendant la saison, maintenance en cas de panne.
