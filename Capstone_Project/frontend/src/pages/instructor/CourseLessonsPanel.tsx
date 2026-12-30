import { useEffect, useState, type FormEvent } from 'react';
import { contentApi } from '../../api/contentApi';
import { extractApiError } from '../../api/httpClient';
import type { Lesson, LessonType } from '../../types/content';
import type { CourseSection } from '../../types/course';

interface Props {
  courseId: string;
  sections: CourseSection[];
  onChanged?: () => void;
}

export function CourseLessonsPanel({ courseId, sections, onChanged }: Props) {
  const [lessons, setLessons] = useState<Lesson[]>([]);
  const [selectedSectionId, setSelectedSectionId] = useState(sections[0]?.id || '');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [lessonType, setLessonType] = useState<LessonType>('TEXT');
  const [textContent, setTextContent] = useState('');
  const [durationSec, setDurationSec] = useState(0);
  const [required, setRequired] = useState(true);
  const [preview, setPreview] = useState(false);
  const [editingLessonId, setEditingLessonId] = useState<string | null>(null);
  const [uploadProgress, setUploadProgress] = useState<Record<string, number>>({});
  const [thumbUploading, setThumbUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = async () => {
    try {
      const list = await contentApi.listCourseLessons(courseId);
      setLessons(list);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  useEffect(() => {
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [courseId]);

  useEffect(() => {
    if (!selectedSectionId && sections.length > 0) setSelectedSectionId(sections[0].id);
  }, [sections, selectedSectionId]);

  const resetForm = () => {
    setEditingLessonId(null);
    setTitle('');
    setDescription('');
    setLessonType('TEXT');
    setTextContent('');
    setDurationSec(0);
    setRequired(true);
    setPreview(false);
  };

  const handleSaveLesson = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedSectionId || !title.trim()) return;
    setError(null);
    setNotice(null);
    try {
      const payload = {
        courseId,
        sectionId: selectedSectionId,
        title: title.trim(),
        description: description.trim() || undefined,
        lessonType,
        textContent: textContent || undefined,
        videoDurationSeconds: durationSec,
        requiredForCompletion: required,
        previewEnabled: preview,
      };
      if (editingLessonId) {
        await contentApi.updateLesson(editingLessonId, payload);
        setNotice('Lesson updated.');
      } else {
        await contentApi.createLesson(payload);
        setNotice('Lesson created as draft.');
      }
      resetForm();
      await load();
      onChanged?.();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleMove = async (sectionId: string, idx: number, dir: -1 | 1) => {
    const secLessons = lessons.filter((l) => l.sectionId === sectionId);
    const target = idx + dir;
    if (target < 0 || target >= secLessons.length) return;
    const copy = [...secLessons];
    const [moved] = copy.splice(idx, 1);
    copy.splice(target, 0, moved);
    setError(null);
    try {
      await contentApi.reorderSectionLessons(sectionId, copy.map((l) => l.id));
      await load();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleUploadMaterial = async (lessonId: string, file: File | undefined) => {
    if (!file) return;
    setError(null);
    setNotice(null);
    setUploadProgress((p) => ({ ...p, [lessonId]: 0 }));
    try {
      await contentApi.uploadMaterial(lessonId, file, file.name, true, (pct) =>
        setUploadProgress((p) => ({ ...p, [lessonId]: pct })),
      );
      setNotice(`Uploaded "${file.name}".`);
      await load();
      onChanged?.();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setUploadProgress((p) => {
        const next = { ...p };
        delete next[lessonId];
        return next;
      });
    }
  };

  const handleThumbnailUpload = async (file: File | undefined) => {
    if (!file) return;
    setThumbUploading(true);
    setError(null);
    setNotice(null);
    try {
      const res = await contentApi.uploadThumbnail(courseId, file);
      setNotice(`Course thumbnail updated (${(res.fileSizeBytes / 1024).toFixed(1)} KB).`);
      onChanged?.();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setThumbUploading(false);
    }
  };

  return (
    <section className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-slate-900">Lessons & Learning Materials</h2>
          <p className="text-xs text-slate-500">
            Add text, video (MP4/WebM up to 200 MB), or document lessons (PDF/DOCX/PPTX/TXT up to 25 MB).
          </p>
        </div>
        <label className="cursor-pointer rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-1.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-100">
          {thumbUploading ? 'Uploading thumbnail...' : 'Upload course thumbnail'}
          <input
            type="file"
            accept="image/png,image/jpeg,image/webp"
            className="hidden"
            onChange={(e) => void handleThumbnailUpload(e.target.files?.[0])}
          />
        </label>
      </div>

      {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700">{error}</div>}
      {notice && <div className="rounded-lg border border-teal-200 bg-teal-50 px-3.5 py-2.5 text-xs text-teal-800">{notice}</div>}

      {sections.length === 0 ? (
        <p className="text-sm text-slate-500">Create a curriculum section above before adding lessons.</p>
      ) : (
        <form onSubmit={(e) => void handleSaveLesson(e)} className="grid gap-3 rounded-xl border border-slate-200 bg-slate-50 p-4 sm:grid-cols-2">
          <select value={selectedSectionId} onChange={(e) => setSelectedSectionId(e.target.value)} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
            {sections.map((s) => (
              <option key={s.id} value={s.id}>{s.title}</option>
            ))}
          </select>
          <select value={lessonType} onChange={(e) => setLessonType(e.target.value as LessonType)} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="TEXT">Text lesson</option>
            <option value="VIDEO">Video lesson</option>
            <option value="DOCUMENT">Document lesson</option>
          </select>
          <input
            type="text"
            required
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Lesson title"
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm sm:col-span-2"
          />
          <input
            type="text"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Short description (optional)"
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
          />
          <input
            type="number"
            min={0}
            value={durationSec}
            onChange={(e) => setDurationSec(Number(e.target.value))}
            placeholder="Duration (seconds)"
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
          />
          <textarea
            rows={3}
            value={textContent}
            onChange={(e) => setTextContent(e.target.value)}
            placeholder="Lesson text / study notes..."
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm sm:col-span-2"
          />
          <div className="flex flex-wrap items-center gap-4 text-xs text-slate-700 sm:col-span-2">
            <label className="flex items-center gap-1.5">
              <input type="checkbox" checked={required} onChange={(e) => setRequired(e.target.checked)} />
              Required for completion
            </label>
            <label className="flex items-center gap-1.5">
              <input type="checkbox" checked={preview} onChange={(e) => setPreview(e.target.checked)} />
              Public preview lesson
            </label>
            <div className="ml-auto flex gap-2">
              {editingLessonId && (
                <button type="button" onClick={resetForm} className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 font-semibold text-slate-700">
                  Cancel
                </button>
              )}
              <button type="submit" className="rounded-lg bg-indigo-600 px-4 py-1.5 font-semibold text-white hover:bg-indigo-700">
                {editingLessonId ? 'Update Lesson' : 'Add Lesson'}
              </button>
            </div>
          </div>
        </form>
      )}

      <div className="space-y-4">
        {sections.map((section) => {
          const secLessons = lessons.filter((l) => l.sectionId === section.id);
          return (
            <div key={section.id} className="rounded-xl border border-slate-200 p-4">
              <h3 className="text-sm font-bold text-slate-900">{section.title}</h3>
              {secLessons.length === 0 ? (
                <p className="mt-1 text-xs text-slate-400">No lessons yet.</p>
              ) : (
                <ul className="mt-3 space-y-2">
                  {secLessons.map((l, idx) => (
                    <li key={l.id} className="rounded-lg border border-slate-100 bg-slate-50 p-3 text-xs">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div>
                          <span className="font-semibold text-slate-900">{idx + 1}. {l.title}</span>{' '}
                          <span className="rounded bg-white px-1.5 py-0.5 text-[10px] font-medium text-slate-600 border">{l.lessonType}</span>{' '}
                          <span className={`rounded px-1.5 py-0.5 text-[10px] font-semibold ${l.published ? 'bg-teal-100 text-teal-800' : 'bg-amber-100 text-amber-800'}`}>
                            {l.published ? 'PUBLISHED' : 'DRAFT'}
                          </span>
                          {l.previewEnabled && <span className="ml-1 rounded bg-indigo-100 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-700">PREVIEW</span>}
                          {!l.requiredForCompletion && <span className="ml-1 rounded bg-slate-200 px-1.5 py-0.5 text-[10px] text-slate-700">OPTIONAL</span>}
                        </div>
                        <div className="flex flex-wrap items-center gap-1.5">
                          <button type="button" onClick={() => void handleMove(section.id, idx, -1)} disabled={idx === 0} className="rounded border bg-white px-1.5 py-0.5 disabled:opacity-40">↑</button>
                          <button type="button" onClick={() => void handleMove(section.id, idx, 1)} disabled={idx === secLessons.length - 1} className="rounded border bg-white px-1.5 py-0.5 disabled:opacity-40">↓</button>
                          <button
                            type="button"
                            onClick={() => {
                              setEditingLessonId(l.id);
                              setSelectedSectionId(l.sectionId);
                              setTitle(l.title);
                              setDescription(l.description || '');
                              setLessonType(l.lessonType);
                              setTextContent(l.textContent || '');
                              setDurationSec(l.videoDurationSeconds);
                              setRequired(l.requiredForCompletion);
                              setPreview(l.previewEnabled);
                            }}
                            className="rounded border bg-white px-2 py-0.5 font-medium text-slate-700"
                          >
                            Edit
                          </button>
                          <button
                            type="button"
                            onClick={async () => {
                              try {
                                await contentApi.setLessonPublished(l.id, !l.published);
                                await load();
                                onChanged?.();
                              } catch (err) {
                                setError(extractApiError(err).message);
                              }
                            }}
                            className="rounded border border-teal-300 bg-teal-50 px-2 py-0.5 font-semibold text-teal-800"
                          >
                            {l.published ? 'Unpublish' : 'Publish'}
                          </button>
                          <label className="cursor-pointer rounded border border-indigo-200 bg-indigo-50 px-2 py-0.5 font-semibold text-indigo-700">
                            {uploadProgress[l.id] !== undefined ? `Uploading ${uploadProgress[l.id]}%` : '+ File'}
                            <input
                              type="file"
                              className="hidden"
                              onChange={(e) => void handleUploadMaterial(l.id, e.target.files?.[0])}
                            />
                          </label>
                          <button
                            type="button"
                            onClick={async () => {
                              if (!window.confirm(`Delete lesson "${l.title}"?`)) return;
                              try {
                                await contentApi.deleteLesson(l.id);
                                await load();
                                onChanged?.();
                              } catch (err) {
                                setError(extractApiError(err).message);
                              }
                            }}
                            className="rounded border border-rose-200 bg-rose-50 px-2 py-0.5 font-semibold text-rose-700"
                          >
                            Delete
                          </button>
                        </div>
                      </div>
                      {l.materials.length > 0 && (
                        <ul className="mt-2 space-y-1 pl-3">
                          {l.materials.map((m) => (
                            <li key={m.id} className="flex items-center justify-between gap-2 text-[11px] text-slate-600">
                              <span>{m.originalFilename} ({(m.fileSizeBytes / 1024).toFixed(1)} KB)</span>
                              <button
                                type="button"
                                onClick={async () => {
                                  if (!window.confirm(`Remove file "${m.originalFilename}"?`)) return;
                                  await contentApi.deleteFile(m.assetId);
                                  await load();
                                  onChanged?.();
                                }}
                                className="text-rose-600 hover:underline"
                              >
                                Remove
                              </button>
                            </li>
                          ))}
                        </ul>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          );
        })}
      </div>
    </section>
  );
}
