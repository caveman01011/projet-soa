'use strict';

// Page de démonstration : elle n'appelle que la passerelle, avec le JWT obtenu à la connexion.
// Tout texte venant de l'API passe par textContent, jamais par innerHTML.

let jeton = sessionStorage.getItem('jeton');
const $ = selecteur => document.querySelector(selecteur);

const LIBELLES = {
  DECLARE: 'Déclaré', EN_EXPERTISE: 'En expertise', INDEMNISATION_EN_COURS: 'Paiement en cours',
  INDEMNISATION_ECHOUEE: 'Paiement échoué', INDEMNISE: 'Indemnisé', REJETE: 'Rejeté',
  ASSIGNEE: 'À expertiser', TERMINEE: 'Rapport déposé', ANNULEE: 'Annulée',
  EN_COURS: 'En cours', REUSSIE: 'Réussie', ECHOUEE: 'Échouée',
  ACTIF: 'Actif', SUSPENDU: 'Suspendu', RESILIE: 'Résilié',
  VOL: 'Vol', INCENDIE: 'Incendie', ACCIDENT: 'Accident', DEGAT_DES_EAUX: 'Dégât des eaux',
  RESERVER: 'Réserver le plafond', VIREMENT: 'Virement (SOAP)', CONFIRMER: 'Confirmer le plafond',
  QUITTANCE: 'Quittance (SOAP)', ANNULER_VIREMENT: 'Annuler le virement', LIBERER: 'Libérer le plafond',
  ASSURE: 'assuré', EXPERT: 'expert', GESTIONNAIRE: 'gestionnaire',
};
const libelle = code => LIBELLES[code] || code;
const TYPES = ['ACCIDENT', 'VOL', 'INCENDIE', 'DEGAT_DES_EAUX'];

async function api(methode, chemin, corps) {
  const entetes = {};
  if (jeton) entetes.Authorization = 'Bearer ' + jeton;
  if (corps) entetes['Content-Type'] = 'application/json';
  const reponse = await fetch('/api' + chemin, { method: methode, headers: entetes, body: corps && JSON.stringify(corps) });
  const contenu = await reponse.json().catch(() => ({}));
  if (!reponse.ok) {
    if (reponse.status === 401 && jeton) deconnecter();
    throw new Error(`${contenu.message || 'Erreur'} (${reponse.status})`);
  }
  return contenu;
}

function dire(texte, ok) {
  const zone = $('#message');
  zone.textContent = texte;
  zone.className = ok ? 'ok' : 'erreur';
  zone.hidden = !texte;
}

/** Crée un élément : el('td', {className: 'nombre'}, 'texte', autreElement) */
function el(nom, proprietes, ...enfants) {
  const e = Object.assign(document.createElement(nom), proprietes);
  e.append(...enfants.filter(x => x !== null && x !== undefined));
  return e;
}

const statut = code => el('span', { className: 'statut ' + code }, libelle(code));
const montant = m => m === undefined || m === null ? '' : m.toLocaleString('fr-FR', { minimumFractionDigits: 3 }) + ' TND';
const jour = d => d ? d.split('-').reverse().join('/') : '';

function tableau(titres, lignes, vide) {
  if (!lignes.length) return el('div', { className: 'cadre' }, el('p', { className: 'vide' }, vide));
  return el('div', { className: 'cadre' }, el('table', {},
    el('thead', {}, el('tr', {}, ...titres.map(t => el('th', { scope: 'col' }, t)))),
    el('tbody', {}, ...lignes.map(cellules => el('tr', {},
      ...cellules.map(c => c instanceof HTMLTableCellElement ? c : el('td', {}, c ?? '')))))));
}

/** Bouton qui lance une action, recharge l'écran puis affiche le texte retourné (ou { erreur: texte }). */
function bouton(texte, action, discret) {
  const b = el('button', { type: 'button', className: discret ? 'discret' : '' }, texte);
  b.onclick = () => executer(b, action);
  return b;
}

async function executer(b, action) {
  b.disabled = true;
  try {
    const message = await action();
    if (message !== undefined) {
      await afficher();
      dire(message.erreur || message, !message.erreur);
    }
  } catch (e) {
    dire(e.message, false);
  } finally {
    b.disabled = false;
  }
}

function formulaire(champs, texteBouton, envoyer) {
  const f = el('form', {}, el('div', { className: 'grille' }, ...champs), el('button', {}, texteBouton));
  f.onsubmit = evenement => {
    evenement.preventDefault();
    executer(f.querySelector('button'), () => envoyer(Object.fromEntries(new FormData(f))));
  };
  return f;
}

const champ = (texte, proprietes) => el('label', {}, texte, el('input', { required: true, ...proprietes }));
const liste = (texte, name, options) => el('label', {}, texte,
  el('select', { name, required: true }, ...options.map(([value, t]) => el('option', { value }, t))));

// --- Écrans par rôle

async function ecranAssure() {
  const [contrats, sinistres, emails] = await Promise.all([
    api('GET', '/contrats'), api('GET', '/sinistres?taille=100'), api('GET', '/notifications').catch(() => [])]);
  const declaration = contrats.length
    ? formulaire([
      liste('Contrat', 'contratId', contrats.map(c => [c.id, c.numero])),
      liste('Type', 'type', TYPES.map(t => [t, libelle(t)])),
      champ('Date du sinistre', { name: 'dateSurvenance', type: 'date', max: new Date().toLocaleDateString('en-CA') }),
      champ('RIB (20 chiffres)', { name: 'ribBeneficiaire', pattern: '[0-9]{20}', inputMode: 'numeric', maxLength: 20 }),
      champ('Description', { name: 'description', maxLength: 2000 }),
    ], 'Déclarer', async d => {
      const s = await api('POST', '/sinistres', { ...d, contratId: Number(d.contratId) });
      return s.statut === 'REJETE' ? { erreur: `Sinistre n° ${s.id} enregistré mais rejeté : ${s.motif}` }
        : `Sinistre n° ${s.id} déclaré`;
    })
    : el('p', { className: 'note' }, 'Vous pourrez déclarer un sinistre dès que votre gestionnaire aura créé votre contrat.');
  const echoues = sinistres.contenu.filter(s => s.statut === 'INDEMNISATION_ECHOUEE');
  const correction = echoues.length ? [
    el('h2', {}, 'Corriger un RIB'),
    formulaire([
      liste('Sinistre', 'id', echoues.map(s => [s.id, `N° ${s.id}`])),
      champ('Nouveau RIB (20 chiffres)', { name: 'rib', pattern: '[0-9]{20}', inputMode: 'numeric', maxLength: 20 }),
    ], 'Enregistrer le RIB', async d => {
      const s = echoues.find(x => String(x.id) === d.id);
      await api('PUT', `/sinistres/${s.id}`, { description: s.description, ribBeneficiaire: d.rib });
      return `RIB du sinistre n° ${s.id} corrigé. Le gestionnaire peut relancer le paiement.`;
    })] : [];
  return [
    el('h2', {}, 'Mes sinistres'),
    tableau(['N°', 'Type', 'Date', 'Statut', 'Montant versé', 'Remarque'], sinistres.contenu.map(s => [
      String(s.id), libelle(s.type), jour(s.dateSurvenance), statut(s.statut),
      el('td', { className: 'nombre' }, montant(s.montantIndemnise)), s.motif]), 'Aucun sinistre déclaré.'),
    ...correction,
    el('h2', {}, 'Déclarer un sinistre'), declaration,
    el('h2', {}, 'Mes contrats'), tableauContrats(contrats),
    el('h2', {}, 'Mes emails (simulés)'),
    tableau(['Sujet', 'Message'], emails.map(n => [n.sujet, n.corps]), 'Aucun email.'),
  ];
}

function tableauContrats(contrats) {
  return tableau(['Numéro', 'Client', 'Période', 'Statut', 'Garantie', 'Franchise', 'Plafond', 'Déjà versé'],
    contrats.flatMap(c => c.garanties.map((g, i) => [
      i ? '' : c.numero, i ? '' : String(c.clientId), i ? '' : `${jour(c.dateDebut)} au ${jour(c.dateFin)}`,
      i ? '' : statut(c.statut), libelle(g.type),
      ...[g.franchise, g.plafond, g.plafondConsomme].map(m => el('td', { className: 'nombre' }, montant(m)))])),
    'Aucun contrat.');
}

async function ecranGestionnaire() {
  const [sinistres, experts, contrats, clients] = await Promise.all([
    api('GET', '/sinistres?taille=100'), api('GET', '/experts'), api('GET', '/contrats'), api('GET', '/clients?role=ASSURE')]);
  const zoneJournal = el('div', {});

  const actions = s => {
    const zone = el('div', { className: 'actions' });
    if (s.statut === 'DECLARE') {
      const choix = el('select', { ariaLabel: `Expert pour le sinistre ${s.id}` },
        ...experts.map(e => el('option', { value: e.id }, e.nom)));
      zone.append(choix, bouton("Désigner l'expert", async () => {
        await api('POST', `/sinistres/${s.id}/expertise`, { expertId: Number(choix.value) });
        return `Expert désigné pour le sinistre n° ${s.id}`;
      }));
    }
    if (s.statut === 'EN_EXPERTISE' || s.statut === 'INDEMNISATION_ECHOUEE') {
      zone.append(bouton(s.statut === 'EN_EXPERTISE' ? 'Indemniser' : 'Relancer', async () => {
        const r = await api('POST', `/sinistres/${s.id}/indemnisation`);
        const texte = `Sinistre n° ${s.id} : ${libelle(r.statut)}${r.motif ? '. ' + r.motif : ''}`;
        return r.statut === 'INDEMNISE' ? texte : { erreur: texte };
      }));
    }
    if (s.statut === 'DECLARE' || s.statut === 'EN_EXPERTISE') {
      zone.append(bouton('Rejeter', async () => {
        await api('POST', `/sinistres/${s.id}/rejet`, { motif: 'Refusé par le gestionnaire' });
        return `Sinistre n° ${s.id} rejeté`;
      }, true));
    }
    if (s.statut.startsWith('INDEMNIS')) {
      zone.append(bouton('Étapes', async () => {
        const etapes = await api('GET', `/sinistres/${s.id}/indemnisation`);
        zoneJournal.replaceChildren(el('h2', { tabIndex: -1 }, `Étapes du paiement, sinistre n° ${s.id}`),
          tableau(['Référence', 'Étape', 'Résultat', 'Essais', 'Détail'], etapes.map(e => [
            e.reference, libelle(e.etape), statut(e.statut), String(e.tentatives), e.detail]), 'Aucune étape.'));
        zoneJournal.firstChild.focus();
      }, true));
    }
    return zone;
  };
  const remarque = s => [s.suspect ? 'À vérifier : déclarations rapprochées.' : '', s.motif || '',
    s.quittanceStatut === 'A_TRAITER_MANUELLEMENT' ? 'Quittance à traiter manuellement.' : ''].filter(Boolean).join(' ');

  return [
    el('h2', {}, 'Sinistres'),
    tableau(['N°', 'Client', 'Type', 'Statut', 'Montant versé', 'Remarque', 'Actions'], sinistres.contenu.map(s => [
      String(s.id), s.clientEmail, libelle(s.type), statut(s.statut),
      el('td', { className: 'nombre' }, montant(s.montantIndemnise)), remarque(s), actions(s)]), 'Aucun sinistre déclaré.'),
    zoneJournal,
    el('h2', {}, 'Contrats'), tableauContrats(contrats),
    el('h2', {}, 'Nouveau contrat'),
    clients.length ? formulaire([
      liste('Client', 'clientId', clients.map(c => [c.id, `${c.nom} (${c.email})`])),
      champ('Début', { name: 'dateDebut', type: 'date' }), champ('Fin', { name: 'dateFin', type: 'date' }),
      liste('Garantie', 'type', TYPES.map(t => [t, libelle(t)])),
      champ('Plafond (TND)', { name: 'plafond', type: 'number', min: 1, step: '0.001' }),
      champ('Franchise (TND)', { name: 'franchise', type: 'number', min: 0, step: '0.001' }),
    ], 'Créer le contrat', async d => {
      const c = await api('POST', '/contrats', { clientId: Number(d.clientId), dateDebut: d.dateDebut, dateFin: d.dateFin,
        garanties: [{ type: d.type, plafond: Number(d.plafond), franchise: Number(d.franchise) }] });
      return `Contrat ${c.numero} créé`;
    }) : el('p', { className: 'note' }, 'Aucun client inscrit.'),
  ];
}

async function ecranExpert() {
  const missions = await api('GET', '/missions');
  const aFaire = missions.filter(m => m.statut === 'ASSIGNEE');
  return [
    el('h2', {}, 'Mes missions'),
    tableau(['N°', 'Sinistre', 'Type', 'Description', 'Statut', 'Dégâts estimés'], missions.map(m => [
      String(m.id), String(m.sinistreId), libelle(m.typeSinistre), m.description, statut(m.statut),
      el('td', { className: 'nombre' }, montant(m.montantEstime))]), 'Aucune mission.'),
    el('h2', {}, 'Déposer un rapport'),
    aFaire.length ? formulaire([
      liste('Mission', 'id', aFaire.map(m => [m.id, `N° ${m.id}, sinistre ${m.sinistreId}`])),
      champ('Dégâts estimés (TND)', { name: 'montantEstime', type: 'number', min: 0, step: '0.001' }),
      champ('Rapport', { name: 'rapport', maxLength: 4000 }),
    ], 'Envoyer le rapport', async d => {
      await api('PUT', `/missions/${d.id}/rapport`, { montantEstime: Number(d.montantEstime), rapport: d.rapport });
      return `Rapport de la mission n° ${d.id} déposé`;
    }) : el('p', { className: 'note' }, 'Toutes vos missions sont terminées.'),
  ];
}

// --- Session

/** Lit le contenu du jeton pour choisir l'écran. Les droits réels sont vérifiés par chaque service. */
function lireJeton() {
  const base64 = jeton.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  return JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(base64), c => c.charCodeAt(0))));
}

async function afficher() {
  $('#connexion').hidden = !!jeton;
  $('#espace').hidden = $('#session').hidden = !jeton;
  if (!jeton) return;
  const u = lireJeton();
  $('#qui').textContent = `${u.nom} (${libelle(u.role)})`;
  const ecran = { ASSURE: ecranAssure, GESTIONNAIRE: ecranGestionnaire, EXPERT: ecranExpert }[u.role];
  $('#espace').replaceChildren(...await ecran());
}

function deconnecter() {
  jeton = null;
  sessionStorage.removeItem('jeton');
  $('#espace').replaceChildren();
  afficher();
}

async function connecter(email, motDePasse) {
  jeton = (await api('POST', '/auth/login', { email, motDePasse })).token;
  sessionStorage.setItem('jeton', jeton);
  return '';
}

function brancher(id, action) {
  $(id).onsubmit = evenement => {
    evenement.preventDefault();
    const f = evenement.target;
    executer(f.querySelector('button'), async () => {
      const resultat = await action(Object.fromEntries(new FormData(f)));
      f.reset();
      return resultat;
    });
  };
}

brancher('#form-connexion', d => connecter(d.email, d.motDePasse));
brancher('#form-inscription', async d => {
  await api('POST', '/auth/register', d);
  return connecter(d.email, d.motDePasse);
});
$('#deconnexion').onclick = () => { dire(''); deconnecter(); };

afficher().catch(e => dire(e.message, false));
