import { useState } from 'react';
import type { ChangeEvent, DragEvent } from 'react';
import type { Translator } from '../i18n';
import { DEPLOYMENT_KEYS } from '../i18n/keys';

type RestartMode = 'none' | 'shutdown-only' | 'spigot-restart-script';

interface DeploymentPanelProps {
  readonly t: Translator;
}

interface DroppedArtifact {
  readonly name: string;
  readonly size: number;
}

const MAX_ARTIFACT_BYTES = 64 * 1024 * 1024;

export function DeploymentPanel({ t }: DeploymentPanelProps) {
  const [artifact, setArtifact] = useState<DroppedArtifact | null>(null);
  const [restartMode, setRestartMode] = useState<RestartMode>('none');
  const [historyQuery, setHistoryQuery] = useState('');
  const [confirmationOpen, setConfirmationOpen] = useState(false);

  const acceptArtifacts = (files: FileList | null) => {
    const file = files?.item(0);
    if (file === undefined || file === null) {
      return;
    }
    const lower = file.name.toLowerCase();
    if (!lower.endsWith('.jar') && !lower.endsWith('.zip') && !lower.endsWith('.json')) {
      setArtifact({ name: file.name, size: file.size });
      return;
    }
    if (file.size > MAX_ARTIFACT_BYTES) {
      setArtifact({ name: file.name, size: file.size });
      return;
    }
    setArtifact({ name: file.name, size: file.size });
  };

  const onDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    acceptArtifacts(event.dataTransfer.files);
  };

  const onFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    acceptArtifacts(event.target.files);
  };

  return (
    <section aria-label={t(DEPLOYMENT_KEYS.title)} className="deployment-panel">
      <p role="status" aria-live="polite">
        {t(DEPLOYMENT_KEYS.notImplemented)}
      </p>

      <div
        onDragOver={(event) => event.preventDefault()}
        onDrop={onDrop}
        className="deployment-dropzone"
        aria-label={t(DEPLOYMENT_KEYS.dropLabel)}
      >
        <label>
          {t(DEPLOYMENT_KEYS.dropLabel)}
          <input
            type="file"
            accept=".jar,.zip,.json,application/java-archive,application/json"
            onChange={onFileChange}
          />
        </label>
        {artifact === null ? null : (
          <p>
            {t(DEPLOYMENT_KEYS.selectedArtifact)} {artifact.name} {artifact.size}
          </p>
        )}
      </div>

      <section aria-label={t(DEPLOYMENT_KEYS.validationTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.validationTitle)}</h3>
        <p>{t(DEPLOYMENT_KEYS.validationNotImplemented)}</p>
      </section>

      <section aria-label={t(DEPLOYMENT_KEYS.planTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.planTitle)}</h3>
        <p>{t(DEPLOYMENT_KEYS.planNotImplemented)}</p>
      </section>

      <fieldset>
        <legend>{t(DEPLOYMENT_KEYS.restartOptions)}</legend>
        <label>
          <input
            type="radio"
            name="restart-mode"
            value="none"
            checked={restartMode === 'none'}
            onChange={() => setRestartMode('none')}
          />
          {t(DEPLOYMENT_KEYS.restartNone)}
        </label>
        <label>
          <input
            type="radio"
            name="restart-mode"
            value="shutdown-only"
            checked={restartMode === 'shutdown-only'}
            onChange={() => setRestartMode('shutdown-only')}
          />
          {t(DEPLOYMENT_KEYS.restartShutdownOnly)}
        </label>
        <label>
          <input
            type="radio"
            name="restart-mode"
            value="spigot-restart-script"
            checked={restartMode === 'spigot-restart-script'}
            onChange={() => setRestartMode('spigot-restart-script')}
          />
          {t(DEPLOYMENT_KEYS.restartSpigotScript)}
        </label>
      </fieldset>

      <button type="button" onClick={() => setConfirmationOpen(true)}>
        {t(DEPLOYMENT_KEYS.confirmOpen)}
      </button>
      {confirmationOpen ? (
        <section role="alertdialog" aria-label={t(DEPLOYMENT_KEYS.confirmTitle)}>
          <h3>{t(DEPLOYMENT_KEYS.confirmTitle)}</h3>
          <p>{t(DEPLOYMENT_KEYS.confirmBody)}</p>
          <button type="button" disabled onClick={() => undefined}>
            {t(DEPLOYMENT_KEYS.confirmSubmit)}
          </button>
          <button type="button" onClick={() => setConfirmationOpen(false)}>
            {t(DEPLOYMENT_KEYS.confirmCancel)}
          </button>
        </section>
      ) : null}

      <section aria-label={t(DEPLOYMENT_KEYS.timelineTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.timelineTitle)}</h3>
        <p>{t(DEPLOYMENT_KEYS.timelineNotImplemented)}</p>
      </section>

      <section aria-label={t(DEPLOYMENT_KEYS.historyTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.historyTitle)}</h3>
        <label>
          {t(DEPLOYMENT_KEYS.historySearch)}
          <input value={historyQuery} onChange={(event) => setHistoryQuery(event.target.value)} />
        </label>
        <p>{t(DEPLOYMENT_KEYS.historyNotImplemented)}</p>
        <p>{historyQuery}</p>
      </section>

      <section aria-label={t(DEPLOYMENT_KEYS.detailTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.detailTitle)}</h3>
        <p>{t(DEPLOYMENT_KEYS.detailNotImplemented)}</p>
      </section>

      <button type="button" disabled>
        {t(DEPLOYMENT_KEYS.rollback)}
      </button>
      <button type="button" disabled>
        {t(DEPLOYMENT_KEYS.cancellation)}
      </button>
    </section>
  );
}
