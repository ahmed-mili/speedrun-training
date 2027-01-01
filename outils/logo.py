"""Dessine pack/overrides/icon.png (512 x 512), l'icône du modpack : TRA / INI / NG. Lancer depuis outils/."""
from PIL import Image

L = {'T': ('#####', '..#..', '..#..', '..#..', '..#..', '..#..'), 'R': ('####.', '#...#', '####.', '#.#..', '#..#.', '#...#'),
     'A': ('.##.', '#..#', '#..#', '####', '#..#', '#..#'), 'I': ('###', '.#.', '.#.', '.#.', '.#.', '###'),
     'N': ('#...#', '##..#', '#.#.#', '#..##', '#...#', '#...#'), 'G': ('.####', '#....', '#.###', '#...#', '#...#', '.###.')}
BLANC, NUIT, ROUGE, JAUNE = (255, 255, 255, 255), (42, 11, 9, 255), (190, 66, 28, 255), (255, 200, 60, 255)
im = Image.new('RGBA', (23, 27))


def bloc(x, y, w, h, c):
    im.paste(c, (x, y, x + w, y + h))


bloc(1, 0, 21, 27, BLANC), bloc(0, 1, 23, 25, BLANC)  # coins rognés
bloc(2, 1, 19, 25, NUIT), bloc(1, 2, 21, 23, NUIT)
bloc(2, 2, 18, 22, ROUGE)
for x, y, h in ((10, 2, 1), (19, 9, 2), (6, 23, 1), (14, 23, 1), (19, 23, 1)):  # entailles du bord, comme MCSR Unranked
    bloc(x, y, 1, h, NUIT)
for n, mot in enumerate(('TRA', 'INI', 'NG')):
    x = 2 + (18 - sum(len(L[c][0]) + 1 for c in mot) + 1) // 2
    for c in mot:
        for r, rang in enumerate(L[c]):
            for i, v in enumerate(rang):
                if v == '#':
                    bloc(x + i, 3 + n * 7 + r, 1, 1, JAUNE if n == 2 else BLANC)
        x += len(L[c][0]) + 1
icone = Image.new('RGBA', (512, 512))
icone.paste(im.resize((23 * 18, 27 * 18), Image.NEAREST), (49, 13))
icone.save('../pack/overrides/icon.png')
